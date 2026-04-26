package com.xu.taskplatform.common.enums;

import lombok.Getter;

/**
 * RabbitMQ 訂單事件類型。
 * <p>對應 routing key 與 high-throughput-order-service 發送的 event 名稱。</p>
 */
@Getter
public enum EventType {

    ORDER_CREATED("order.created"),
    ORDER_PAID("order.paid"),
    ORDER_CANCELLED("order.cancelled"),
    ORDER_EXPIRED("order.expired"),
    INVENTORY_DEDUCTED("inventory.deducted"),
    INVENTORY_RELEASED("inventory.released");

    private final String routingKey;

    EventType(String routingKey) {
        this.routingKey = routingKey;
    }

    public static EventType fromRoutingKey(String routingKey) {
        for (EventType t : values()) {
            if (t.routingKey.equals(routingKey)) {
                return t;
            }
        }
        throw new IllegalArgumentException("未知的 routing key: " + routingKey);
    }
}
