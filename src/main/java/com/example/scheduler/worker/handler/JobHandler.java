package com.example.scheduler.worker.handler;

import com.example.scheduler.domain.Job;

public interface JobHandler {
    String name();
    void execute(Job job) throws Exception;
}
