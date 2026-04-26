package com.xu.taskplatform.controller;

import com.xu.taskplatform.common.ApiResponse;
import com.xu.taskplatform.common.ErrorCode;
import com.xu.taskplatform.common.PageResult;
import com.xu.taskplatform.common.enums.EventStatus;
import com.xu.taskplatform.common.enums.EventType;
import com.xu.taskplatform.dto.EventDto;
import com.xu.taskplatform.dto.OrderEventMessage;
import com.xu.taskplatform.dto.SimulateEventRequest;
import com.xu.taskplatform.entity.EventInbox;
import com.xu.taskplatform.event.OrderEventProducer;
import com.xu.taskplatform.exception.ResourceNotFoundException;
import com.xu.taskplatform.mapper.EventMapper;
import com.xu.taskplatform.repository.EventInboxRepository;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

@Tag(name = "Events")
@RestController
@RequestMapping("/api/events")
@RequiredArgsConstructor
public class EventController {

    private final EventInboxRepository eventInboxRepository;
    private final EventMapper eventMapper;
    private final OrderEventProducer orderEventProducer;

    @Operation(summary = "查詢事件列表 (分頁)")
    @GetMapping
    public ApiResponse<PageResult<EventDto>> list(
            @RequestParam(required = false) EventStatus status,
            @RequestParam(required = false) EventType type,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "receivedAt"));
        Page<EventInbox> result;
        if (status != null) {
            result = eventInboxRepository.findByStatus(status, pageable);
        } else if (type != null) {
            result = eventInboxRepository.findByEventType(type, pageable);
        } else {
            result = eventInboxRepository.findAll(pageable);
        }
        return ApiResponse.ok(PageResult.of(result, eventMapper::toDto));
    }

    @Operation(summary = "查詢單一事件")
    @GetMapping("/{id}")
    public ApiResponse<EventDto> get(@PathVariable Long id) {
        EventInbox e = eventInboxRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException(ErrorCode.EVENT_NOT_FOUND, "找不到事件 " + id));
        return ApiResponse.ok(eventMapper.toDto(e));
    }

    @Operation(summary = "模擬發送一筆事件 (測試用，會直接送進 RabbitMQ exchange)")
    @PostMapping("/simulate")
    public ApiResponse<Map<String, Object>> simulate(@Valid @RequestBody SimulateEventRequest req) {
        String eventId = req.getEventId() != null ? req.getEventId() : UUID.randomUUID().toString();
        OrderEventMessage msg = OrderEventMessage.builder()
                .eventId(eventId)
                .eventType(req.getEventType().getRoutingKey())
                .orderId(req.getOrderId() != null ? req.getOrderId() : UUID.randomUUID().toString())
                .userId(req.getUserId() != null ? req.getUserId() : "demo-user")
                .amount(req.getAmount())
                .quantity(req.getQuantity())
                .productId(req.getProductId())
                .occurredAt(Instant.now())
                .attributes(req.getAttributes())
                .build();
        orderEventProducer.publish(msg);
        return ApiResponse.ok(Map.of("eventId", eventId, "routingKey", req.getEventType().getRoutingKey()));
    }
}
