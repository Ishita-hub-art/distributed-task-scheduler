package com.example.scheduler.worker.handler;

import com.example.scheduler.domain.Job;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

@Component
public class DefaultJobHandler implements JobHandler {

    private static final Logger log = LoggerFactory.getLogger(DefaultJobHandler.class);

    @Override
    public String name() {
        return "default";
    }

    @Override
    public void execute(Job job) throws Exception {
        log.info("Running default handler for job {} with payload '{}'", job.getId(), job.getPayload());
        Thread.sleep(2000);
        if (job.getPayload() != null && job.getPayload().toUpperCase().contains("FAIL")) {
            throw new IllegalStateException("Simulated failure requested by payload");
        }
    }
}
