package com.xu.taskplatform.task;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import org.springframework.stereotype.Service;

/**
 * 將任務丟到 ThreadPool 非同步執行。實際的執行邏輯由 TaskRunner 負責。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class TaskDispatcher {

    private final TaskRunner taskRunner;

    @Qualifier("taskExecutor")
    private final ThreadPoolTaskExecutor executor;

    public void dispatch(String taskId) {
        executor.execute(() -> {
            try {
                taskRunner.run(taskId);
            } catch (Exception ex) {
                log.error("TaskRunner unhandled exception for taskId={}", taskId, ex);
            }
        });
    }
}
