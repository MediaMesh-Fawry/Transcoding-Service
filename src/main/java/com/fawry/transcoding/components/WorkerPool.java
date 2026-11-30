package com.fawry.transcoding.components;

import java.util.UUID;
import java.util.concurrent.atomic.AtomicBoolean;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import org.springframework.stereotype.Component;
import jakarta.annotation.PreDestroy;

@Component 
public class WorkerPool {
    private final ThreadPoolTaskExecutor executor;
    private final TranscodingWorker worker;
    private final int workerCount;

    private final AtomicBoolean running = new AtomicBoolean(false);

    public WorkerPool(
        ThreadPoolTaskExecutor executor, 
        TranscodingWorker worker,
        @Value ("${transcoding.workers:4}") int workerCount
    ) {
        this.executor = executor;
        this.worker = worker;
        this.workerCount = workerCount;
    }

    @EventListener(ApplicationReadyEvent.class) 
    public void start() {
        if (!running.compareAndSet(false, true)) return;

        for (int i = 0; i < workerCount; i++) {
            String workerId = UUID.randomUUID().toString();
            executor.execute(() -> worker.run(workerId, running));
        }
    }

    @PreDestroy 
    public void stop() {
        running.set(false);
        executor.shutdown();
    }
}
