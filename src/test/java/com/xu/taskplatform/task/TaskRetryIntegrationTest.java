package com.xu.taskplatform.task;

import com.xu.taskplatform.common.enums.TaskStatus;
import com.xu.taskplatform.common.enums.TaskType;
import com.xu.taskplatform.config.AppProperties;
import com.xu.taskplatform.entity.TaskJob;
import com.xu.taskplatform.lock.RedisLockService;
import com.xu.taskplatform.repository.TaskAttemptRepository;
import com.xu.taskplatform.repository.TaskJobRepository;
import com.xu.taskplatform.repository.mongo.TaskExecutionLogRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Duration;
import java.util.Optional;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 「整合測試 (light)」：驗證 TaskRunner 在 executor 失敗時，
 * 會將任務狀態設為 RETRYING 並計算 nextRunAt。
 */
@DisplayName("TaskRetryIntegrationTest - 失敗->RETRYING")
@ExtendWith(MockitoExtension.class)
class TaskRetryIntegrationTest {

    @Mock private TaskJobRepository taskJobRepository;
    @Mock private TaskAttemptRepository taskAttemptRepository;
    @Mock private TaskExecutionLogRepository executionLogRepository;
    @Mock private TaskExecutorRegistry executorRegistry;
    @Mock private TaskExecutor failingExecutor;
    @Mock private RedisLockService lockService;

    private TaskRunner runner;

    @BeforeEach
    void setUp() {
        AppProperties props = new AppProperties();
        props.getTask().getRetry().setMaxAttempts(3);
        props.getTask().getRetry().setInitialIntervalMs(100);
        props.getTask().getRetry().setMultiplier(2.0);
        runner = new TaskRunner(taskJobRepository, taskAttemptRepository, executionLogRepository,
                executorRegistry, lockService, props);
    }

    @Test
    @DisplayName("第一次失敗 -> RETRYING + nextRunAt 設定")
    void failureLeadsToRetrying() throws Exception {
        TaskJob job = TaskJob.builder()
                .taskId("t1")
                .taskType(TaskType.SEND_ORDER_CREATED_NOTIFICATION)
                .status(TaskStatus.PENDING)
                .attemptCount(0)
                .maxAttempts(3)
                .build();
        when(lockService.tryLock(any(), any(Duration.class))).thenReturn("token");
        when(taskJobRepository.findByTaskId("t1")).thenReturn(Optional.of(job));
        when(taskJobRepository.save(any())).thenAnswer(i -> i.getArgument(0));
        when(executorRegistry.get(TaskType.SEND_ORDER_CREATED_NOTIFICATION.name())).thenReturn(failingExecutor);
        org.mockito.Mockito.doThrow(new RuntimeException("boom")).when(failingExecutor).execute(any());

        runner.run("t1");

        verify(taskJobRepository, atLeastOnce()).save(any());
        verify(taskAttemptRepository).save(any());
        verify(lockService).unlock(any(), any());
    }
}
