package com.xu.taskplatform.task;

import com.xu.taskplatform.common.enums.TaskStatus;
import com.xu.taskplatform.config.AppProperties;
import com.xu.taskplatform.document.TaskExecutionLog;
import com.xu.taskplatform.entity.TaskAttempt;
import com.xu.taskplatform.entity.TaskJob;
import com.xu.taskplatform.lock.RedisLockService;
import com.xu.taskplatform.repository.TaskAttemptRepository;
import com.xu.taskplatform.repository.TaskJobRepository;
import com.xu.taskplatform.repository.mongo.TaskExecutionLogRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.util.UUID;

/**
 * 任務執行核心：
 * <ol>
 *   <li>取分散式鎖 (Redis)</li>
 *   <li>更新狀態為 RUNNING</li>
 *   <li>呼叫對應 TaskExecutor</li>
 *   <li>成功 -> SUCCESS；失敗 -> 計算下次重試時間，<= max 進入 RETRYING；> max 進入 DEAD_LETTER</li>
 *   <li>記錄 task_attempts 與 MongoDB task_execution_logs</li>
 * </ol>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class TaskRunner {

    private final TaskJobRepository taskJobRepository;
    private final TaskAttemptRepository taskAttemptRepository;
    private final TaskExecutionLogRepository executionLogRepository;
    private final TaskExecutorRegistry executorRegistry;
    private final RedisLockService lockService;
    private final AppProperties appProperties;

    public void run(String taskId) {
        String workerId = "worker-" + Thread.currentThread().getName();
        String lockKey = "task:" + taskId;
        Duration ttl = Duration.ofSeconds(appProperties.getLock().getTaskTtlSeconds());
        String token = lockService.tryLock(lockKey, ttl);
        if (token == null) {
            log.info("Task {} is locked by another worker, skip", taskId);
            return;
        }
        try {
            doRun(taskId, workerId);
        } finally {
            lockService.unlock(lockKey, token);
        }
    }

    @Transactional
    public void doRun(String taskId, String workerId) {
        TaskJob job = taskJobRepository.findByTaskId(taskId).orElse(null);
        if (job == null) {
            log.warn("Task not found taskId={}", taskId);
            return;
        }
        if (job.getStatus() == TaskStatus.SUCCESS
                || job.getStatus() == TaskStatus.CANCELLED
                || job.getStatus() == TaskStatus.DEAD_LETTER) {
            log.debug("Task {} already in terminal status {}", taskId, job.getStatus());
            return;
        }

        int attemptNo = job.getAttemptCount() + 1;
        Instant startedAt = Instant.now();
        job.setStatus(TaskStatus.RUNNING);
        job.setStartedAt(startedAt);
        job.setAttemptCount(attemptNo);
        taskJobRepository.save(job);

        TaskExecutor executor;
        try {
            executor = executorRegistry.get(job.getTaskType().name());
        } catch (Exception ex) {
            handleFailure(job, attemptNo, startedAt, workerId, ex);
            return;
        }

        try {
            executor.execute(job);
            // success
            Instant finished = Instant.now();
            long durationMs = Duration.between(startedAt, finished).toMillis();
            job.setStatus(TaskStatus.SUCCESS);
            job.setCompletedAt(finished);
            job.setLastError(null);
            taskJobRepository.save(job);
            taskAttemptRepository.save(TaskAttempt.builder()
                    .taskId(taskId)
                    .attemptNo(attemptNo)
                    .result("SUCCESS")
                    .startedAt(startedAt)
                    .finishedAt(finished)
                    .durationMs(durationMs)
                    .workerId(workerId)
                    .build());
            executionLogRepository.save(TaskExecutionLog.builder()
                    .id(UUID.randomUUID().toString())
                    .taskId(taskId)
                    .taskType(job.getTaskType().name())
                    .orderId(job.getOrderId())
                    .attemptNo(attemptNo)
                    .status("SUCCESS")
                    .workerId(workerId)
                    .durationMs(durationMs)
                    .recordedAt(finished)
                    .build());
            log.info("Task SUCCESS taskId={} type={} attempt={} durationMs={}",
                    taskId, job.getTaskType(), attemptNo, durationMs);
        } catch (Exception ex) {
            handleFailure(job, attemptNo, startedAt, workerId, ex);
        }
    }

    private void handleFailure(TaskJob job, int attemptNo, Instant startedAt, String workerId, Exception ex) {
        Instant finished = Instant.now();
        long durationMs = Duration.between(startedAt, finished).toMillis();
        String errMsg = truncate(ex.getMessage(), 950);
        log.warn("Task FAILED taskId={} attempt={} error={}", job.getTaskId(), attemptNo, errMsg);

        boolean canRetry = attemptNo < job.getMaxAttempts();
        TaskStatus newStatus = canRetry ? TaskStatus.RETRYING : TaskStatus.DEAD_LETTER;
        job.setStatus(newStatus);
        job.setLastError(errMsg);
        if (canRetry) {
            long backoffMs = (long) (appProperties.getTask().getRetry().getInitialIntervalMs()
                    * Math.pow(appProperties.getTask().getRetry().getMultiplier(), attemptNo - 1));
            job.setNextRunAt(Instant.now().plusMillis(backoffMs));
        } else {
            job.setCompletedAt(finished);
        }
        taskJobRepository.save(job);

        taskAttemptRepository.save(TaskAttempt.builder()
                .taskId(job.getTaskId())
                .attemptNo(attemptNo)
                .result(newStatus.name())
                .errorMessage(errMsg)
                .startedAt(startedAt)
                .finishedAt(finished)
                .durationMs(durationMs)
                .workerId(workerId)
                .build());

        executionLogRepository.save(TaskExecutionLog.builder()
                .id(UUID.randomUUID().toString())
                .taskId(job.getTaskId())
                .taskType(job.getTaskType().name())
                .orderId(job.getOrderId())
                .attemptNo(attemptNo)
                .status(newStatus.name())
                .workerId(workerId)
                .durationMs(durationMs)
                .errorMessage(errMsg)
                .recordedAt(finished)
                .build());
    }

    private static String truncate(String s, int max) {
        if (s == null) return null;
        return s.length() <= max ? s : s.substring(0, max);
    }
}
