package com.example.locallife.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.task.TaskExecutor;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;

@Configuration
public class AsyncConfig {

    @Bean("cacheRebuildExecutor")
    TaskExecutor cacheRebuildExecutor() {
        return executor("cache-rebuild-", 2, 4, 200);
    }

    @Bean("orderExecutor")
    TaskExecutor orderExecutor() {
        return executor("order-consumer-", 4, 8, 1000);
    }

    private ThreadPoolTaskExecutor executor(String prefix, int core, int max, int capacity) {
        ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
        executor.setThreadNamePrefix(prefix);
        executor.setCorePoolSize(core);
        executor.setMaxPoolSize(max);
        executor.setQueueCapacity(capacity);
        executor.setWaitForTasksToCompleteOnShutdown(true);
        executor.setAwaitTerminationSeconds(10);
        return executor;
    }
}

