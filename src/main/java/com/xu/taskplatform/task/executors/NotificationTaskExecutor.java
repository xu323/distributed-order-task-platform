package com.xu.taskplatform.task.executors;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.xu.taskplatform.common.enums.NotificationChannel;
import com.xu.taskplatform.common.enums.TaskType;
import com.xu.taskplatform.dto.OrderEventMessage;
import com.xu.taskplatform.entity.TaskJob;
import com.xu.taskplatform.notification.NotificationService;
import com.xu.taskplatform.task.TaskExecutor;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

@Slf4j
@RequiredArgsConstructor
public abstract class NotificationTaskExecutor implements TaskExecutor {

    protected final NotificationService notificationService;
    protected final ObjectMapper objectMapper;

    @Override
    public void execute(TaskJob job) throws Exception {
        OrderEventMessage payload = parsePayload(job);
        String recipient = recipientFor(payload);
        notificationService.send(
                channel(),
                job.getTaskId(),
                job.getOrderId(),
                recipient,
                subject(payload),
                content(payload)
        );
    }

    protected NotificationChannel channel() {
        return NotificationChannel.EMAIL;
    }

    protected String recipientFor(OrderEventMessage payload) {
        if (payload != null && payload.getUserId() != null) {
            return "user-" + payload.getUserId() + "@example.com";
        }
        return "unknown@example.com";
    }

    protected abstract String subject(OrderEventMessage payload);

    protected abstract String content(OrderEventMessage payload);

    protected OrderEventMessage parsePayload(TaskJob job) throws Exception {
        if (job.getPayload() == null) return null;
        return objectMapper.readValue(job.getPayload(), OrderEventMessage.class);
    }

    @Component
    public static class OrderCreatedNotification extends NotificationTaskExecutor {
        public OrderCreatedNotification(NotificationService n, ObjectMapper m) { super(n, m); }
        @Override public String supports() { return TaskType.SEND_ORDER_CREATED_NOTIFICATION.name(); }
        @Override protected String subject(OrderEventMessage p) { return "您的訂單已成立"; }
        @Override protected String content(OrderEventMessage p) {
            return "感謝您下單，訂單編號 " + (p != null ? p.getOrderId() : "(未知)") + "。";
        }
    }

    @Component
    public static class PaymentSuccessNotification extends NotificationTaskExecutor {
        public PaymentSuccessNotification(NotificationService n, ObjectMapper m) { super(n, m); }
        @Override public String supports() { return TaskType.SEND_PAYMENT_SUCCESS_NOTIFICATION.name(); }
        @Override protected String subject(OrderEventMessage p) { return "您的付款已完成"; }
        @Override protected String content(OrderEventMessage p) {
            return "您的訂單 " + (p != null ? p.getOrderId() : "") + " 已完成付款，將盡快出貨。";
        }
    }

    @Component
    public static class OrderCancelledNotification extends NotificationTaskExecutor {
        public OrderCancelledNotification(NotificationService n, ObjectMapper m) { super(n, m); }
        @Override public String supports() { return TaskType.SEND_ORDER_CANCELLED_NOTIFICATION.name(); }
        @Override protected String subject(OrderEventMessage p) { return "您的訂單已取消"; }
        @Override protected String content(OrderEventMessage p) {
            return "您的訂單 " + (p != null ? p.getOrderId() : "") + " 已被取消。";
        }
    }
}
