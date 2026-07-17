package com.example.demo.controller;

import org.springframework.batch.core.Job;
import org.springframework.batch.core.JobExecution;
import org.springframework.batch.core.JobParameters;
import org.springframework.batch.core.JobParametersBuilder;
import org.springframework.batch.core.launch.JobLauncher;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/jobs")
public class JobController {

    private final JobLauncher launcher;
    private final Job job;
   
    private final Job exportCustomersJob;

    public JobController(JobLauncher launcher, @Qualifier("runJob") Job job,
    	    @Qualifier("exportCustomersJob") Job exportCustomersJob) {
        this.launcher = launcher;
        this.job = job;
		this.exportCustomersJob = exportCustomersJob;
    }

    @PostMapping("/importCustomers")
    public String run() {
        try {
            JobParameters params = new JobParametersBuilder()
                    .addLong("startAt", System.currentTimeMillis()) // make each run unique
                    .toJobParameters();

            JobExecution exec = launcher.run(job, params);
            return "✅ Job launched: " + exec.getStatus();
        } catch (Exception e) {
            e.printStackTrace();
            return "❌ Failed: " + e.getMessage();
        }
    }
    @PostMapping("/exportcustomersTocsv")
    public String exportCsv() {
        try {
            JobParameters params = new JobParametersBuilder()
                    .addLong("time", System.currentTimeMillis())
                    .toJobParameters();

            launcher.run(exportCustomersJob, params);
            return "CSV Export Started ✅ File: /export/customers_export.csv";

        } catch (Exception e) {
            return "❌ Export Failed: " + e.getMessage();
        }
    }
    
}