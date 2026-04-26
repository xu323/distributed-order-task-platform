package com.xu.taskplatform.task.executors;

import com.xu.taskplatform.common.enums.TaskType;
import com.xu.taskplatform.entity.TaskJob;
import com.xu.taskplatform.task.TaskExecutor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * 模擬建立出貨任務 (此處只記 log，實際應該呼叫 WMS / 出貨系統 API)。
 */
@Slf4j
@Component
public class ShippingTaskExecutor implements TaskExecutor {

    @Override
    public String supports() {
        return TaskType.CREATE_SHIPPING_TASK.name();
    }

    @Override
    public void execute(TaskJob job) {
        log.info("[Mock WMS] 建立出貨任務 orderId={} taskId={}", job.getOrderId(), job.getTaskId());
    }
}
