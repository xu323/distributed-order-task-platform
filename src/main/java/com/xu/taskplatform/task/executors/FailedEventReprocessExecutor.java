package com.xu.taskplatform.task.executors;

import com.xu.taskplatform.common.enums.TaskType;
import com.xu.taskplatform.entity.TaskJob;
import com.xu.taskplatform.task.TaskExecutor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * 從 dead letter 重送的事件，會重新跑一次 ingestion。
 * 此 executor 主要用於可調度的「失敗事件重播」任務 (預留擴充用)。
 */
@Slf4j
@Component
public class FailedEventReprocessExecutor implements TaskExecutor {

    @Override
    public String supports() {
        return TaskType.FAILED_EVENT_REPROCESS.name();
    }

    @Override
    public void execute(TaskJob job) {
        log.info("[Reprocess] 失敗事件重播任務 taskId={} eventId={}", job.getTaskId(), job.getEventId());
    }
}
