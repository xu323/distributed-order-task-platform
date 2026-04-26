package com.xu.taskplatform.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.amqp.core.AcknowledgeMode;
import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.DirectExchange;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.rabbit.config.SimpleRabbitListenerContainerFactory;
import org.springframework.amqp.rabbit.connection.ConnectionFactory;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.Map;

/**
 * RabbitMQ topology：
 * <ul>
 *   <li>order.events.exchange (topic) - 主交換機，由 high-throughput-order-service 發送事件</li>
 *   <li>order.events.retry (direct) - retry 用，TTL 到期回主 exchange</li>
 *   <li>order.events.dlx (fanout-like topic) - 死信交換機</li>
 *   <li>每個 routing key 對應一個 queue，並設定 DLX 指向 dead letter</li>
 *   <li>order.events.dlq - dead letter queue (持久化、不過期，等待人工/API reprocess)</li>
 * </ul>
 */
@Configuration
@RequiredArgsConstructor
public class RabbitMqConfig {

    private final AppProperties appProperties;

    public static final String QK_ORDER_CREATED = "order-created";
    public static final String QK_ORDER_PAID = "order-paid";
    public static final String QK_ORDER_CANCELLED = "order-cancelled";
    public static final String QK_ORDER_EXPIRED = "order-expired";
    public static final String QK_INVENTORY_DEDUCTED = "inventory-deducted";
    public static final String QK_INVENTORY_RELEASED = "inventory-released";
    public static final String QK_RETRY = "retry";
    public static final String QK_DLQ = "dead-letter";

    @Bean
    public MessageConverter jsonMessageConverter(ObjectMapper objectMapper) {
        return new Jackson2JsonMessageConverter(objectMapper);
    }

    @Bean
    public RabbitTemplate rabbitTemplate(ConnectionFactory cf, MessageConverter conv) {
        RabbitTemplate t = new RabbitTemplate(cf);
        t.setMessageConverter(conv);
        t.setMandatory(true);
        return t;
    }

    @Bean
    public SimpleRabbitListenerContainerFactory rabbitListenerContainerFactory(
            ConnectionFactory cf, MessageConverter conv) {
        SimpleRabbitListenerContainerFactory f = new SimpleRabbitListenerContainerFactory();
        f.setConnectionFactory(cf);
        f.setMessageConverter(conv);
        f.setAcknowledgeMode(AcknowledgeMode.MANUAL);
        f.setPrefetchCount(8);
        f.setConcurrentConsumers(2);
        f.setMaxConcurrentConsumers(8);
        f.setDefaultRequeueRejected(false);
        return f;
    }

    // ============ Exchanges ============
    @Bean
    public TopicExchange orderEventsExchange() {
        return new TopicExchange(appProperties.getRabbit().getExchange(), true, false);
    }

    @Bean
    public DirectExchange retryExchange() {
        return new DirectExchange(appProperties.getRabbit().getRetryExchange(), true, false);
    }

    @Bean
    public TopicExchange dlxExchange() {
        return new TopicExchange(appProperties.getRabbit().getDlxExchange(), true, false);
    }

    // ============ Queues ============
    private Queue buildPrimaryQueue(String queueName, String dlxRoutingKey) {
        return QueueBuilder.durable(queueName)
                .withArgument("x-dead-letter-exchange", appProperties.getRabbit().getDlxExchange())
                .withArgument("x-dead-letter-routing-key", dlxRoutingKey)
                .build();
    }

    @Bean
    public Queue orderCreatedQueue() {
        return buildPrimaryQueue(qName(QK_ORDER_CREATED), routingKey(QK_ORDER_CREATED));
    }

    @Bean
    public Queue orderPaidQueue() {
        return buildPrimaryQueue(qName(QK_ORDER_PAID), routingKey(QK_ORDER_PAID));
    }

    @Bean
    public Queue orderCancelledQueue() {
        return buildPrimaryQueue(qName(QK_ORDER_CANCELLED), routingKey(QK_ORDER_CANCELLED));
    }

    @Bean
    public Queue orderExpiredQueue() {
        return buildPrimaryQueue(qName(QK_ORDER_EXPIRED), routingKey(QK_ORDER_EXPIRED));
    }

    @Bean
    public Queue inventoryDeductedQueue() {
        return buildPrimaryQueue(qName(QK_INVENTORY_DEDUCTED), routingKey(QK_INVENTORY_DEDUCTED));
    }

    @Bean
    public Queue inventoryReleasedQueue() {
        return buildPrimaryQueue(qName(QK_INVENTORY_RELEASED), routingKey(QK_INVENTORY_RELEASED));
    }

    /**
     * 重試 queue：將訊息暫存指定 TTL 後送回主 exchange。
     * dead-letter-routing-key 設為 # 不適用，這裡使用 message header 上的 routing key。
     */
    @Bean
    public Queue retryQueue() {
        return QueueBuilder.durable(qName(QK_RETRY))
                .withArgument("x-message-ttl", appProperties.getTask().getRetry().getInitialIntervalMs())
                .withArgument("x-dead-letter-exchange", appProperties.getRabbit().getExchange())
                .build();
    }

    /**
     * Dead Letter Queue：永久保留失敗訊息，等待 API/手動 reprocess。
     */
    @Bean
    public Queue deadLetterQueue() {
        return QueueBuilder.durable(qName(QK_DLQ)).build();
    }

    // ============ Bindings ============
    @Bean
    public Binding bOrderCreated() {
        return BindingBuilder.bind(orderCreatedQueue()).to(orderEventsExchange()).with(routingKey(QK_ORDER_CREATED));
    }

    @Bean
    public Binding bOrderPaid() {
        return BindingBuilder.bind(orderPaidQueue()).to(orderEventsExchange()).with(routingKey(QK_ORDER_PAID));
    }

    @Bean
    public Binding bOrderCancelled() {
        return BindingBuilder.bind(orderCancelledQueue()).to(orderEventsExchange()).with(routingKey(QK_ORDER_CANCELLED));
    }

    @Bean
    public Binding bOrderExpired() {
        return BindingBuilder.bind(orderExpiredQueue()).to(orderEventsExchange()).with(routingKey(QK_ORDER_EXPIRED));
    }

    @Bean
    public Binding bInventoryDeducted() {
        return BindingBuilder.bind(inventoryDeductedQueue()).to(orderEventsExchange()).with(routingKey(QK_INVENTORY_DEDUCTED));
    }

    @Bean
    public Binding bInventoryReleased() {
        return BindingBuilder.bind(inventoryReleasedQueue()).to(orderEventsExchange()).with(routingKey(QK_INVENTORY_RELEASED));
    }

    @Bean
    public Binding bRetry() {
        // Retry queue 使用 direct exchange + 固定 routing key (retry)
        return BindingBuilder.bind(retryQueue()).to(retryExchange()).with("retry");
    }

    @Bean
    public Binding bDlq() {
        // DLQ 接收所有 dlx 上的 message
        return BindingBuilder.bind(deadLetterQueue()).to(dlxExchange()).with("#");
    }

    // ============ Helpers ============
    private String qName(String key) {
        Map<String, String> queues = appProperties.getRabbit().getQueues();
        String fallback = switch (key) {
            case QK_ORDER_CREATED -> "order.created.queue";
            case QK_ORDER_PAID -> "order.paid.queue";
            case QK_ORDER_CANCELLED -> "order.cancelled.queue";
            case QK_ORDER_EXPIRED -> "order.expired.queue";
            case QK_INVENTORY_DEDUCTED -> "inventory.deducted.queue";
            case QK_INVENTORY_RELEASED -> "inventory.released.queue";
            case QK_RETRY -> "order.events.retry.queue";
            case QK_DLQ -> "order.events.dlq";
            default -> throw new IllegalStateException("unknown queue key " + key);
        };
        return queues.getOrDefault(key, fallback);
    }

    private String routingKey(String key) {
        Map<String, String> rks = appProperties.getRabbit().getRoutingKeys();
        String fallback = switch (key) {
            case QK_ORDER_CREATED -> "order.created";
            case QK_ORDER_PAID -> "order.paid";
            case QK_ORDER_CANCELLED -> "order.cancelled";
            case QK_ORDER_EXPIRED -> "order.expired";
            case QK_INVENTORY_DEDUCTED -> "inventory.deducted";
            case QK_INVENTORY_RELEASED -> "inventory.released";
            default -> throw new IllegalStateException("unknown routing key " + key);
        };
        return rks.getOrDefault(key, fallback);
    }
}
