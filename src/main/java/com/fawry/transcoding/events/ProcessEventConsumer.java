package com.fawry.transcoding.events;

import org.springframework.stereotype.Component;

import com.fawry.transcoding.services.JobService;

import org.springframework.amqp.rabbit.annotation.RabbitListener;

@Component 
public class ProcessEventConsumer {

    private final JobService jobService;

    public ProcessEventConsumer(JobService jobService) {
        this.jobService = jobService;
    }

    @RabbitListener
    public void handle(ProcessEvent event) {
        jobService.handle(event);
    }
}
