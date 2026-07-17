package com.example.demo.batch;

import java.time.LocalDateTime;

import org.springframework.batch.core.Job;
import org.springframework.batch.core.SkipListener;
import org.springframework.batch.core.Step;
import org.springframework.batch.core.configuration.annotation.EnableBatchProcessing;
import org.springframework.batch.core.configuration.annotation.StepScope;
import org.springframework.batch.core.job.builder.JobBuilder;
import org.springframework.batch.core.repository.JobRepository;
import org.springframework.batch.core.step.builder.StepBuilder;
import org.springframework.batch.item.database.BeanPropertyItemSqlParameterSourceProvider;
import org.springframework.batch.item.database.JdbcBatchItemWriter;
import org.springframework.batch.item.file.FlatFileItemReader;
import org.springframework.batch.item.file.LineMapper;
import org.springframework.batch.item.file.mapping.BeanWrapperFieldSetMapper;
import org.springframework.batch.item.file.mapping.DefaultLineMapper;
import org.springframework.batch.item.file.transform.DelimitedLineTokenizer;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.ClassPathResource;
import org.springframework.format.datetime.standard.DateTimeFormatterRegistrar;
import org.springframework.format.support.FormattingConversionService;
import org.springframework.transaction.PlatformTransactionManager;

import com.example.demo.entity.Customer;
import com.example.demo.entity.SkippedRecord;
import com.example.demo.repo.SkippedRecordRepository;

@Configuration
@EnableBatchProcessing
public class SpringBatchConfig {

	private final CustomerProcessor processor;
	private final SkippedRecordRepository skippedRepo;
	private final javax.sql.DataSource dataSource;

	public SpringBatchConfig(CustomerProcessor processor, SkippedRecordRepository skippedRepo,
			javax.sql.DataSource dataSource) {
		this.processor = processor;
		this.skippedRepo = skippedRepo;
		this.dataSource = dataSource;
	}

	// Each thread reads only its assigned part of CSV
	/*
	 * Why stepscope It ensures each worker gets a fresh instance of this reader,
	 * with its own start/end. No sharing, no locking, no race conditions. Perfect
	 * for parallel reads.
	 */
	@Bean
	@StepScope
	public FlatFileItemReader<Customer> reader(@Value("#{stepExecutionContext[start]}") Integer start,
			@Value("#{stepExecutionContext[end]}") Integer end) {

		FlatFileItemReader<Customer> r = new FlatFileItemReader<>();
		r.setResource(new ClassPathResource("customers.csv"));
		// Skip header + all lines before this partition’s start

		r.setLinesToSkip(start);// start already assumes header is line 0
		// Only read THIS partition’s max rows

		r.setMaxItemCount(end - start + 1);
		// CSV → Customer mapping
		r.setLineMapper(lineMapper());
		return r;
	}

	@Bean(name = "batchConversionService")
	public FormattingConversionService batchConversionService() {
		FormattingConversionService service = new FormattingConversionService();
		DateTimeFormatterRegistrar registrar = new DateTimeFormatterRegistrar();
		registrar.setDateFormatter(java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd"));
		registrar.registerFormatters(service);
		return service;
	}

	private LineMapper<Customer> lineMapper() {
		DelimitedLineTokenizer tokenizer = new DelimitedLineTokenizer();
		tokenizer.setDelimiter(",");
		tokenizer.setStrict(true);// rows with wrong column counts are rejected (go to skip).
		tokenizer.setNames("firstName", "lastName", "email", "gender", "contactNo", "country", "dob");
		BeanWrapperFieldSetMapper<Customer> map = new BeanWrapperFieldSetMapper<>();
		map.setTargetType(Customer.class);
		map.setConversionService(batchConversionService());

		DefaultLineMapper<Customer> lm = new DefaultLineMapper<>();
		lm.setLineTokenizer(tokenizer);
		lm.setFieldSetMapper(map);
		return lm;
	}

	@Bean
	public JdbcBatchItemWriter<Customer> writer() {
		JdbcBatchItemWriter<Customer> writer = new JdbcBatchItemWriter<>();
		writer.setDataSource(dataSource);
		writer.setSql("INSERT INTO CUSTOMERS_INFO (FIRST_NAME, LAST_NAME, EMAIL, GENDER, CONTACT, COUNTRY, DOB) "
				+ "VALUES (:firstName, :lastName, :email, :gender, :contactNo, :country, :dob)");
		writer.setItemSqlParameterSourceProvider(new BeanPropertyItemSqlParameterSourceProvider<>());
		return writer;
	}

	// Capture failed data rows
	@Bean
	public SkipListener<Customer, Customer> skipListener() {
		return new SkipListener<>() {
			public void onSkipInProcess(Customer c, Throwable t) {
				SkippedRecord r = new SkippedRecord();
				r.setRecordData(c.toString());
				r.setErrorMessage(t.getMessage());
				r.setCreatedAt(LocalDateTime.now());
				skippedRepo.save(r);
			}
		};
	}

	// Worker Step
	@Bean
	public Step workerStep(JobRepository repo, PlatformTransactionManager tx) {
		return new StepBuilder("worker-step", repo).<Customer, Customer>chunk(2000, tx)// big chunks = fewer commits
				.reader(reader(null, null)) // step-scoped: values injected at runtime
				.processor(processor).writer(writer()).faultTolerant().skip(RuntimeException.class)
				.skipLimit(Integer.MAX_VALUE).listener(skipListener()).build();
	}

	// Thread Pool = match CPU cores
	@Bean
	public org.springframework.core.task.TaskExecutor taskExecutor() {
		var ex = new org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor();
		ex.setCorePoolSize(4);
		ex.setMaxPoolSize(4);
		ex.setQueueCapacity(2000);
		ex.setThreadNamePrefix("partition-thread-");
		ex.initialize();
		return ex;
	}

	// Partition Step
	@Bean
	public Step partitionStep(JobRepository repo, PlatformTransactionManager tx) {
		return new StepBuilder("partition-step", repo).partitioner("worker-step", new CustomerPartitioner())// produces
																											// start/end
																											// per
																											// worker
				.step(workerStep(repo, tx)) // the child step each worker runs
				.gridSize(4) // how many partitions (≈ threads)
				.taskExecutor(taskExecutor()) // run them in parallel
				.build();
	}

	// Job to run
	@Bean(name = "runJob")
	public Job job(JobRepository repo, Step partitionStep) {
		return new JobBuilder("importCustomers", repo).start(partitionStep).build();
	}
}
