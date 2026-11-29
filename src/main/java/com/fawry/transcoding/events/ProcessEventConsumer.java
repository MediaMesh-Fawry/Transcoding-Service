package com.fawry.transcoding.events;

import org.springframework.stereotype.Component;
import org.springframework.amqp.rabbit.annotation.RabbitListener;

@Component 
public class ProcessEventConsumer {

    @RabbitListener
    public void handle(ProcessEvent event) {
        // Check idempotency
        // Persist a job
    }
}
