package com.example.scheduler.worker.handler;

import com.example.scheduler.domain.Job;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

@Component
public class EmailJobHandler implements JobHandler {

    private static final Logger log = LoggerFactory.getLogger(EmailJobHandler.class);

    @Override
    public String name() {
        return "email";
    }

    @Override
    public void execute(Job job) throws Exception {
        log.info("Sending welcome email for job {} payload '{}'", job.getId(), job.getPayload());
        Thread.sleep(500);
        log.info("Email sent for job {}", job.getId());
    }
}
