package com.xu.taskplatform.event;

import com.xu.taskplatform.config.AppProperties;
import com.xu.taskplatform.dto.OrderEventMessage;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.core.MessageProperties;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Service;

import java.util.UUID;

/**
 * 提供 demo / 測試 / 模擬 high-throughput-order-service 用的 publisher。
 * <p>正式環境中此 publisher 不會被使用，事件由 high-throughput-order-service 發送。</p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class OrderEventProducer {

    private final RabbitTemplate rabbitTemplate;
    private final AppProperties appProperties;

    public String publish(OrderEventMessage event) {
        if (event.getEventId() == null) {
            event.setEventId(UUID.randomUUID().toString());
        }
        String exchange = appProperties.getRabbit().getExchange();
        String routingKey = event.getEventType();
        rabbitTemplate.convertAndSend(exchange, routingKey, event, message -> {
            MessageProperties props = message.getMessageProperties();
            props.setMessageId(event.getEventId());
            props.setHeader("eventId", event.getEventId());
            props.setHeader("eventType", event.getEventType());
            return message;
        });
        log.info("Published event eventId={} routingKey={}", event.getEventId(), routingKey);
        return event.getEventId();
    }
}
