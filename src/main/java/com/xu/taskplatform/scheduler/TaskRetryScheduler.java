package com.xu.taskplatform.scheduler;

import com.xu.taskplatform.common.enums.TaskStatus;
import com.xu.taskplatform.entity.TaskJob;
import com.xu.taskplatform.repository.TaskJobRepository;
import com.xu.taskplatform.task.TaskDispatcher;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.PageRequest;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.List;

/**
 * 定期掃描 RETRYING 狀態任務，達到 nextRunAt 後派發。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class TaskRetryScheduler {

    private static final int BATCH = 50;

    private final TaskJobRepository taskJobRepository;
    private final TaskDispatcher taskDispatcher;

    @Scheduled(fixedDelayString = "${app.scheduler.retry-fixed-delay-ms:5000}")
    public void retryDueTasks() {
        Instant now = Instant.now();
        List<TaskJob> due = taskJobRepository.findRunnable(TaskStatus.RETRYING, now, PageRequest.of(0, BATCH));
        if (due.isEmpty()) return;
        log.debug("Retry scheduler picked {} tasks", due.size());
        for (TaskJob job : due) {
            taskDispatcher.dispatch(job.getTaskId());
        }
    }
}
