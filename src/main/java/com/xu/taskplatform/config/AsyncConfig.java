package com.xu.taskplatform.config;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.aop.interceptor.AsyncUncaughtExceptionHandler;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.AsyncConfigurer;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;

import java.util.concurrent.Executor;
import java.util.concurrent.ThreadPoolExecutor;

/**
 * ThreadPool 設定。
 * <p>專供任務引擎背景執行使用，與 Spring 預設 SimpleAsyncTaskExecutor 解耦。</p>
 */
@Slf4j
@Configuration
@RequiredArgsConstructor
public class AsyncConfig implements AsyncConfigurer {

    private final AppProperties appProperties;

    @Bean(name = "taskExecutor")
    public ThreadPoolTaskExecutor taskExecutor() {
        ThreadPoolTaskExecutor exec = new ThreadPoolTaskExecutor();
        AppProperties.Task.Pool pool = appProperties.getTask().getPool();
        exec.setCorePoolSize(pool.getCoreSize());
        exec.setMaxPoolSize(pool.getMaxSize());
        exec.setQueueCapacity(pool.getQueueCapacity());
        exec.setThreadNamePrefix(pool.getThreadNamePrefix());
        exec.setWaitForTasksToCompleteOnShutdown(true);
        exec.setAwaitTerminationSeconds(20);
        // 滿載時讓呼叫者執行 (back-pressure)，避免任務遺失
        exec.setRejectedExecutionHandler(new ThreadPoolExecutor.CallerRunsPolicy());
        exec.initialize();
        return exec;
    }

    @Override
    public Executor getAsyncExecutor() {
        return taskExecutor();
    }

    @Override
    public AsyncUncaughtExceptionHandler getAsyncUncaughtExceptionHandler() {
        return (ex, method, params) ->
                log.error("Async method {} threw exception", method.getName(), ex);
    }
}
