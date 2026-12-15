package com.example.scheduler.worker.handler;

import com.example.scheduler.domain.Job;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

@Component
public class ReportJobHandler implements JobHandler {

    private static final Logger log = LoggerFactory.getLogger(ReportJobHandler.class);

    @Override
    public String name() {
        return "report";
    }

    @Override
    public void execute(Job job) throws Exception {
        log.info("Generating sales report for job {}", job.getId());
        Thread.sleep(2000);
        log.info("Report generated for job {}", job.getId());
    }
}
