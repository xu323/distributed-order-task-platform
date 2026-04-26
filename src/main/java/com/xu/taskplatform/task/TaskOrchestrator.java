package com.xu.taskplatform.task;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.xu.taskplatform.common.enums.EventType;
import com.xu.taskplatform.common.enums.TaskStatus;
import com.xu.taskplatform.common.enums.TaskType;
import com.xu.taskplatform.config.AppProperties;
import com.xu.taskplatform.dto.OrderEventMessage;
import com.xu.taskplatform.entity.EventInbox;
import com.xu.taskplatform.entity.TaskJob;
import com.xu.taskplatform.repository.TaskJobRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * 將事件轉換為任務：
 * <pre>
 * order.created       -> SEND_ORDER_CREATED_NOTIFICATION
 * order.paid          -> SEND_PAYMENT_SUCCESS_NOTIFICATION + CREATE_SHIPPING_TASK
 * order.cancelled     -> SEND_ORDER_CANCELLED_NOTIFICATION + RELEASE_INVENTORY_COMPENSATION
 * order.expired       -> RELEASE_INVENTORY_COMPENSATION
 * inventory.deducted  -> (記錄 only，不建立任務)
 * inventory.released  -> INVENTORY_RELEASED_RECORD
 * </pre>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class TaskOrchestrator {

    private final TaskJobRepository taskJobRepository;
    private final TaskDispatcher taskDispatcher;
    private final ObjectMapper objectMapper;
    private final AppProperties appProperties;

    @Transactional
    public List<TaskJob> handleEvent(EventInbox inbox, OrderEventMessage payload) {
        EventType type = inbox.getEventType();
        List<TaskJob> created = new ArrayList<>();
        switch (type) {
            case ORDER_CREATED ->
                    created.add(saveTask(inbox, payload, TaskType.SEND_ORDER_CREATED_NOTIFICATION));
            case ORDER_PAID -> {
                created.add(saveTask(inbox, payload, TaskType.SEND_PAYMENT_SUCCESS_NOTIFICATION));
                created.add(saveTask(inbox, payload, TaskType.CREATE_SHIPPING_TASK));
            }
            case ORDER_CANCELLED -> {
                created.add(saveTask(inbox, payload, TaskType.SEND_ORDER_CANCELLED_NOTIFICATION));
                created.add(saveTask(inbox, payload, TaskType.RELEASE_INVENTORY_COMPENSATION));
            }
            case ORDER_EXPIRED ->
                    created.add(saveTask(inbox, payload, TaskType.RELEASE_INVENTORY_COMPENSATION));
            case INVENTORY_RELEASED ->
                    created.add(saveTask(inbox, payload, TaskType.INVENTORY_RELEASED_RECORD));
            case INVENTORY_DEDUCTED -> log.debug("inventory.deducted recorded only, no task");
        }
        // 觸發非同步派發
        for (TaskJob job : created) {
            taskDispatcher.dispatch(job.getTaskId());
        }
        return created;
    }

    private TaskJob saveTask(EventInbox inbox, OrderEventMessage payload, TaskType type) {
        TaskJob job = TaskJob.builder()
                .taskId(UUID.randomUUID().toString())
                .taskType(type)
                .status(TaskStatus.PENDING)
                .eventId(inbox.getEventId())
                .orderId(inbox.getOrderId())
                .maxAttempts(appProperties.getTask().getRetry().getMaxAttempts())
                .attemptCount(0)
                .payload(toJsonSafe(payload))
                .build();
        return taskJobRepository.save(job);
    }

    private String toJsonSafe(Object o) {
        try {
            return objectMapper.writeValueAsString(o);
        } catch (JsonProcessingException ex) {
            log.warn("Cannot serialize payload, fallback to toString", ex);
            return o == null ? null : o.toString();
        }
    }
}
