package com.xu.taskplatform.dto;

import com.xu.taskplatform.common.enums.EventType;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.Map;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SimulateEventRequest {

    @NotNull
    private EventType eventType;

    private String eventId;

    private String orderId;

    private String userId;

    private BigDecimal amount;

    private Integer quantity;

    private String productId;

    private Map<String, Object> attributes;
}
