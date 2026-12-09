package com.fawry.transcoding.config;

import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;

@Configuration 
public class WorkerConfig {
    @Bean 
    ThreadPoolTaskExecutor workerExecutor(
        @Value("${transcoding.workers:4}") int workers
    ) {
        ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();

        executor.setCorePoolSize(workers);
        executor.setMaxPoolSize(workers);
        executor.setQueueCapacity(0);
        executor.setThreadNamePrefix("transcoding-worker-");
        executor.setWaitForTasksToCompleteOnShutdown(true);
        executor.setAwaitTerminationSeconds(30);
        
        executor.initialize();
        return executor;
    }

    @Bean (destroyMethod = "shutdown")
    ScheduledExecutorService heartbeatExecutor() {
        return Executors.newScheduledThreadPool(4);
    }
}
