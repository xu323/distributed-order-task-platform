package com.xu.taskplatform.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Map;

/**
 * 從 high-throughput-order-service 收到的訂單事件訊息格式。
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class OrderEventMessage {

    /** 全域唯一事件 id (idempotency 主鍵) */
    private String eventId;

    /** 事件類型，例如 order.created */
    private String eventType;

    /** 訂單 id */
    private String orderId;

    /** 使用者 id */
    private String userId;

    /** 訂單金額 */
    private BigDecimal amount;

    /** 數量 */
    private Integer quantity;

    /** 商品 id */
    private String productId;

    /** 事件原始時間 */
    private Instant occurredAt;

    /** 自由附加欄位 */
    private Map<String, Object> attributes;
}
