package com.xu.taskplatform.task.executors;

import com.xu.taskplatform.common.enums.TaskType;
import com.xu.taskplatform.entity.TaskJob;
import com.xu.taskplatform.task.TaskExecutor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * 模擬庫存補償 (取消/過期訂單觸發)。實際應呼叫庫存服務 release API。
 */
@Slf4j
@Component
public class InventoryCompensationExecutor implements TaskExecutor {

    @Override
    public String supports() {
        return TaskType.RELEASE_INVENTORY_COMPENSATION.name();
    }

    @Override
    public void execute(TaskJob job) {
        log.info("[Mock Inventory] 庫存補償釋放 orderId={} taskId={}", job.getOrderId(), job.getTaskId());
    }
}
