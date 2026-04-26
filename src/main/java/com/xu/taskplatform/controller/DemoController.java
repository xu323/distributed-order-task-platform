package com.xu.taskplatform.controller;

import com.xu.taskplatform.common.ApiResponse;
import com.xu.taskplatform.common.enums.EventType;
import com.xu.taskplatform.dto.OrderEventMessage;
import com.xu.taskplatform.event.OrderEventProducer;
import com.xu.taskplatform.repository.DeadLetterMessageRepository;
import com.xu.taskplatform.repository.EventInboxRepository;
import com.xu.taskplatform.repository.NotificationRepository;
import com.xu.taskplatform.repository.ReconciliationJobRepository;
import com.xu.taskplatform.repository.TaskAttemptRepository;
import com.xu.taskplatform.repository.TaskJobRepository;
import com.xu.taskplatform.repository.mongo.ErrorLogRepository;
import com.xu.taskplatform.repository.mongo.NotificationPayloadLogRepository;
import com.xu.taskplatform.repository.mongo.RawEventLogRepository;
import com.xu.taskplatform.repository.mongo.TaskExecutionLogRepository;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Demo / Admin endpoints。<br>
 * <strong>注意：</strong>正式環境請以 spring profile 或 security 限制使用。
 */
@Tag(name = "Admin / Demo")
@Slf4j
@RestController
@RequestMapping("/api/demo")
@RequiredArgsConstructor
public class DemoController {

    private final OrderEventProducer producer;

    private final EventInboxRepository eventInboxRepository;
    private final TaskJobRepository taskJobRepository;
    private final TaskAttemptRepository taskAttemptRepository;
    private final NotificationRepository notificationRepository;
    private final DeadLetterMessageRepository deadLetterMessageRepository;
    private final ReconciliationJobRepository reconciliationJobRepository;

    private final RawEventLogRepository rawEventLogRepository;
    private final TaskExecutionLogRepository taskExecutionLogRepository;
    private final NotificationPayloadLogRepository notificationPayloadLogRepository;
    private final ErrorLogRepository errorLogRepository;

    @Operation(summary = "建立示範事件 (順著 order.created → order.paid → inventory.deducted)")
    @PostMapping("/seed")
    public ApiResponse<Map<String, Object>> seed(
            @RequestParam(defaultValue = "3") int count) {
        Map<String, Object> result = new HashMap<>();
        int total = Math.max(1, Math.min(count, 50));
        result.put("requested", total);
        for (int i = 0; i < total; i++) {
            String orderId = "demo-order-" + UUID.randomUUID();
            publishOne(EventType.ORDER_CREATED, orderId);
            publishOne(EventType.INVENTORY_DEDUCTED, orderId);
            publishOne(EventType.ORDER_PAID, orderId);
        }
        return ApiResponse.ok(result, "已產生 " + total + " 組示範事件");
    }

    @Operation(summary = "重置示範資料 (清空 events / tasks / notifications / dead letters / 對帳 / mongo logs)")
    @PostMapping("/reset")
    public ApiResponse<Map<String, Object>> reset() {
        eventInboxRepository.deleteAll();
        taskAttemptRepository.deleteAll();
        taskJobRepository.deleteAll();
        notificationRepository.deleteAll();
        deadLetterMessageRepository.deleteAll();
        reconciliationJobRepository.deleteAll();

        rawEventLogRepository.deleteAll();
        taskExecutionLogRepository.deleteAll();
        notificationPayloadLogRepository.deleteAll();
        errorLogRepository.deleteAll();
        return ApiResponse.ok(Map.of("status", "reset done"));
    }

    @Operation(summary = "發送 6 種事件各一筆 (測試 routing 是否正確)")
    @PostMapping("/publish-sample-events")
    public ApiResponse<List<String>> publishSampleEvents() {
        String orderId = "sample-" + UUID.randomUUID();
        return ApiResponse.ok(List.of(
                publishOne(EventType.ORDER_CREATED, orderId),
                publishOne(EventType.INVENTORY_DEDUCTED, orderId),
                publishOne(EventType.ORDER_PAID, orderId),
                publishOne(EventType.ORDER_CANCELLED, orderId + "-x"),
                publishOne(EventType.ORDER_EXPIRED, orderId + "-y"),
                publishOne(EventType.INVENTORY_RELEASED, orderId + "-x")
        ));
    }

    private String publishOne(EventType type, String orderId) {
        OrderEventMessage msg = OrderEventMessage.builder()
                .eventId(UUID.randomUUID().toString())
                .eventType(type.getRoutingKey())
                .orderId(orderId)
                .userId("demo-user")
                .amount(new BigDecimal("199.99"))
                .quantity(1)
                .productId("SKU-DEMO-001")
                .occurredAt(Instant.now())
                .build();
        return producer.publish(msg);
    }
}
