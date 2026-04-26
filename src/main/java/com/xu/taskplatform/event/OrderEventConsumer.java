package com.xu.taskplatform.event;

import com.rabbitmq.client.Channel;
import com.xu.taskplatform.deadletter.DeadLetterService;
import com.xu.taskplatform.dto.OrderEventMessage;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.stereotype.Component;

import java.io.IOException;

/**
 * RabbitMQ consumer：訂閱 6 個訂單事件 queue。
 * <p>採用 manual ack：</p>
 * <ul>
 *   <li>處理成功 -> basicAck</li>
 *   <li>idempotency 命中 (重複) -> basicAck (視為已成功)</li>
 *   <li>處理失敗 -> basicNack(requeue=false)，由 DLX 進入 dead letter queue</li>
 * </ul>
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class OrderEventConsumer {

    private final EventIngestService eventIngestService;
    private final DeadLetterService deadLetterService;

    @RabbitListener(queues = "${app.rabbit.queues.order-created:order.created.queue}")
    public void onOrderCreated(@Payload OrderEventMessage msg, Message rawMsg, Channel channel) throws IOException {
        handle(msg, rawMsg, channel, "order.created");
    }

    @RabbitListener(queues = "${app.rabbit.queues.order-paid:order.paid.queue}")
    public void onOrderPaid(@Payload OrderEventMessage msg, Message rawMsg, Channel channel) throws IOException {
        handle(msg, rawMsg, channel, "order.paid");
    }

    @RabbitListener(queues = "${app.rabbit.queues.order-cancelled:order.cancelled.queue}")
    public void onOrderCancelled(@Payload OrderEventMessage msg, Message rawMsg, Channel channel) throws IOException {
        handle(msg, rawMsg, channel, "order.cancelled");
    }

    @RabbitListener(queues = "${app.rabbit.queues.order-expired:order.expired.queue}")
    public void onOrderExpired(@Payload OrderEventMessage msg, Message rawMsg, Channel channel) throws IOException {
        handle(msg, rawMsg, channel, "order.expired");
    }

    @RabbitListener(queues = "${app.rabbit.queues.inventory-deducted:inventory.deducted.queue}")
    public void onInventoryDeducted(@Payload OrderEventMessage msg, Message rawMsg, Channel channel) throws IOException {
        handle(msg, rawMsg, channel, "inventory.deducted");
    }

    @RabbitListener(queues = "${app.rabbit.queues.inventory-released:inventory.released.queue}")
    public void onInventoryReleased(@Payload OrderEventMessage msg, Message rawMsg, Channel channel) throws IOException {
        handle(msg, rawMsg, channel, "inventory.released");
    }

    @RabbitListener(queues = "${app.rabbit.queues.dead-letter:order.events.dlq}")
    public void onDeadLetter(@Payload(required = false) Object payloadObj, Message rawMsg, Channel channel,
                             @Header(name = "x-death", required = false) Object xDeath) throws IOException {
        long tag = rawMsg.getMessageProperties().getDeliveryTag();
        try {
            deadLetterService.recordFromMessage(rawMsg);
            channel.basicAck(tag, false);
        } catch (Exception ex) {
            log.error("Failed to record dead letter, ack to avoid loop", ex);
            channel.basicAck(tag, false);
        }
    }

    private void handle(OrderEventMessage msg, Message rawMsg, Channel channel, String routingKey) throws IOException {
        long tag = rawMsg.getMessageProperties().getDeliveryTag();
        try {
            EventIngestService.IngestResult result = eventIngestService.ingest(msg, routingKey);
            log.debug("Consumed routingKey={} eventId={} result={}", routingKey,
                    msg != null ? msg.getEventId() : null, result);
            channel.basicAck(tag, false);
        } catch (Exception ex) {
            log.error("Consume failed routingKey={} eventId={}, sending to DLX",
                    routingKey, msg != null ? msg.getEventId() : null, ex);
            // requeue=false -> DLX
            channel.basicNack(tag, false, false);
        }
    }
}
