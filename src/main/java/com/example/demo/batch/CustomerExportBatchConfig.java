package com.example.demo.batch;

import javax.sql.DataSource;

import org.springframework.batch.core.Job;
import org.springframework.batch.core.Step;
import org.springframework.batch.core.job.builder.JobBuilder;
import org.springframework.batch.core.repository.JobRepository;
import org.springframework.batch.core.step.builder.StepBuilder;
import org.springframework.batch.item.database.JdbcCursorItemReader;
import org.springframework.batch.item.file.FlatFileItemWriter;
import org.springframework.batch.item.file.builder.FlatFileItemWriterBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.FileSystemResource;
import org.springframework.jdbc.core.BeanPropertyRowMapper;
import org.springframework.transaction.PlatformTransactionManager;

import com.example.demo.entity.Customer;

@Configuration
public class CustomerExportBatchConfig {

    private final DataSource dataSource;

    public CustomerExportBatchConfig(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    @Bean
    public JdbcCursorItemReader<Customer> customerDbReader() {
        JdbcCursorItemReader<Customer> reader = new JdbcCursorItemReader<>();
        reader.setDataSource(dataSource);
        reader.setSql("SELECT CUSTOMER_ID, FIRST_NAME, LAST_NAME, EMAIL, GENDER, CONTACT, COUNTRY, DOB " +
                      "FROM CUSTOMERS_INFO WHERE COUNTRY IN ('USA', 'Canada')");
        reader.setRowMapper(new BeanPropertyRowMapper<>(Customer.class));
        return reader;
    }

    @Bean
    public FlatFileItemWriter<Customer> customerCsvWriter() {

        return new FlatFileItemWriterBuilder<Customer>()
                .name("customerCsvWriter")
                .resource(new FileSystemResource("export/customers_export.csv"))
                .delimited()
                .delimiter(",")
                .names("firstName", "lastName", "email", "gender", "contactNo", "country", "dob")
                .headerCallback(writer -> writer.write("FIRST_NAME,LAST_NAME,EMAIL,GENDER,CONTACT,COUNTRY,DOB"))
                .build();
    }

    @Bean
    public Step exportCsvStep(JobRepository repo, PlatformTransactionManager tx) {
        return new StepBuilder("export-csv-step", repo)
                .<Customer, Customer>chunk(1000, tx)
                .reader(customerDbReader())
                .writer(customerCsvWriter())
                .build();
    }

    @Bean(name = "exportCustomersJob")
    public Job exportJob(JobRepository repo, Step exportCsvStep) {
        return new JobBuilder("exportCustomersJob", repo)
                .start(exportCsvStep)
                .build();
    }
}
