package com.example.scheduler.worker.handler;

import com.example.scheduler.domain.Job;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Component
public class JobHandlerRegistry {

    private final Map<String, JobHandler> handlers;
    private final JobHandler defaultHandler;

    public JobHandlerRegistry(List<JobHandler> handlers, DefaultJobHandler defaultHandler) {
        this.handlers = handlers.stream()
                .collect(Collectors.toMap(h -> h.name().toLowerCase(Locale.ROOT), Function.identity()));
        this.defaultHandler = defaultHandler;
    }

    public void execute(Job job) throws Exception {
        JobHandler handler = handlers.getOrDefault(job.getName().toLowerCase(Locale.ROOT), defaultHandler);
        handler.execute(job);
    }
}
