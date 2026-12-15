package com.example.scheduler.worker.handler;

import com.example.scheduler.domain.Job;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

@Component
public class ImageJobHandler implements JobHandler {

    private static final Logger log = LoggerFactory.getLogger(ImageJobHandler.class);

    @Override
    public String name() {
        return "image";
    }

    @Override
    public void execute(Job job) throws Exception {
        log.info("Resizing image for job {}", job.getId());
        Thread.sleep(1500);
        log.info("Image resized for job {}", job.getId());
    }
}
