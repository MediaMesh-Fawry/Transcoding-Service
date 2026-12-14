package com.fawry.transcoding.controllers;

import org.springframework.web.bind.annotation.RestController;

import com.fawry.transcoding.events.ProcessEvent;
import com.fawry.transcoding.services.JobService;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;


@RestController
@RequestMapping ("/api/transcoding")
public class JobController {
    private final JobService jobService;

    public JobController(JobService jobService) {
        this.jobService = jobService;
    }

    @PostMapping("/do")
    public void postMethodName(@RequestBody ProcessEvent event) {
        jobService.handle(event);
    }
    
}
