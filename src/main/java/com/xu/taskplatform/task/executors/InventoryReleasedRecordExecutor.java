package com.xu.taskplatform.task.executors;

import com.xu.taskplatform.common.enums.TaskType;
import com.xu.taskplatform.entity.TaskJob;
import com.xu.taskplatform.task.TaskExecutor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

@Slf4j
@Component
public class InventoryReleasedRecordExecutor implements TaskExecutor {

    @Override
    public String supports() {
        return TaskType.INVENTORY_RELEASED_RECORD.name();
    }

    @Override
    public void execute(TaskJob job) {
        log.info("[Mock Inventory] 紀錄庫存釋放事件 orderId={} taskId={}", job.getOrderId(), job.getTaskId());
    }
}
