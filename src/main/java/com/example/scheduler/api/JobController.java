package com.example.scheduler.api;

import com.example.scheduler.api.dto.CreateJobRequest;
import com.example.scheduler.api.dto.ExecutionResponse;
import com.example.scheduler.api.dto.JobResponse;
import com.example.scheduler.domain.JobStatus;
import com.example.scheduler.service.JobService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/jobs")
public class JobController {

    private final JobService jobService;

    public JobController(JobService jobService) {
        this.jobService = jobService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public JobResponse create(@Valid @RequestBody CreateJobRequest request) {
        return jobService.create(request);
    }

    @GetMapping("/{id}")
    public JobResponse get(@PathVariable UUID id) {
        return jobService.get(id);
    }

    @GetMapping("/{id}/executions")
    public List<ExecutionResponse> executions(@PathVariable UUID id) {
        return jobService.executions(id);
    }

    @GetMapping
    public Page<JobResponse> list(@RequestParam(required = false) JobStatus status,
                                  @RequestParam(defaultValue = "0") int page,
                                  @RequestParam(defaultValue = "20") int size) {
        return jobService.list(status, page, Math.min(size, 100));
    }

    @DeleteMapping("/{id}")
    public JobResponse cancel(@PathVariable UUID id) {
        return jobService.cancel(id);
    }
}
