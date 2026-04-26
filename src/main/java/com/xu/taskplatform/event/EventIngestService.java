package com.xu.taskplatform.event;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.xu.taskplatform.common.enums.EventStatus;
import com.xu.taskplatform.common.enums.EventType;
import com.xu.taskplatform.document.RawEventLog;
import com.xu.taskplatform.dto.OrderEventMessage;
import com.xu.taskplatform.entity.EventInbox;
import com.xu.taskplatform.idempotency.IdempotencyService;
import com.xu.taskplatform.repository.EventInboxRepository;
import com.xu.taskplatform.repository.mongo.RawEventLogRepository;
import com.xu.taskplatform.task.TaskOrchestrator;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.bson.Document;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

/**
 * 事件接收與保存：
 * <ol>
 *   <li>第一層去重 - Redis SETNX (IdempotencyService)</li>
 *   <li>第二層去重 - MySQL event_inbox.event_id 唯一索引</li>
 *   <li>原始 payload 寫入 MongoDB raw_event_logs</li>
 *   <li>呼叫 TaskOrchestrator 建立後續任務</li>
 * </ol>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class EventIngestService {

    private final IdempotencyService idempotencyService;
    private final EventInboxRepository eventInboxRepository;
    private final RawEventLogRepository rawEventLogRepository;
    private final TaskOrchestrator taskOrchestrator;
    private final ObjectMapper objectMapper;

    public enum IngestResult {
        ACCEPTED, DUPLICATED, FAILED
    }

    @Transactional
    public IngestResult ingest(OrderEventMessage message, String routingKey) {
        if (message == null || message.getEventId() == null) {
            log.warn("Reject event - missing eventId");
            return IngestResult.FAILED;
        }
        String eventId = message.getEventId();

        // Layer 1：Redis SETNX
        if (!idempotencyService.tryAcquire(eventId)) {
            recordDuplicate(eventId, message, routingKey);
            return IngestResult.DUPLICATED;
        }

        // Layer 2：MySQL unique index 防護
        if (eventInboxRepository.existsByEventId(eventId)) {
            log.info("Event already in inbox eventId={}", eventId);
            recordDuplicate(eventId, message, routingKey);
            return IngestResult.DUPLICATED;
        }

        EventType eventType;
        try {
            eventType = routingKey != null
                    ? EventType.fromRoutingKey(routingKey)
                    : EventType.valueOf(safeUpperRoutingKey(message.getEventType()));
        } catch (Exception ex) {
            log.warn("Unknown event type for eventId={} routingKey={} ex={}", eventId, routingKey, ex.getMessage());
            idempotencyService.release(eventId);
            return IngestResult.FAILED;
        }

        try {
            RawEventLog log = saveRawLog(message, eventType, routingKey);
            EventInbox inbox = EventInbox.builder()
                    .eventId(eventId)
                    .eventType(eventType)
                    .orderId(message.getOrderId())
                    .routingKey(routingKey)
                    .status(EventStatus.RECEIVED)
                    .rawLogId(log.getId())
                    .build();
            eventInboxRepository.save(inbox);

            taskOrchestrator.handleEvent(inbox, message);

            inbox.setStatus(EventStatus.PROCESSED);
            inbox.setProcessedAt(Instant.now());
            return IngestResult.ACCEPTED;
        } catch (DataIntegrityViolationException dup) {
            log.warn("Duplicate detected via DB unique index eventId={}", eventId);
            return IngestResult.DUPLICATED;
        } catch (Exception ex) {
            log.error("Ingest failed eventId={}", eventId, ex);
            idempotencyService.release(eventId);
            throw ex;
        }
    }

    private RawEventLog saveRawLog(OrderEventMessage message, EventType eventType, String routingKey) {
        Document payload = new Document();
        try {
            Map<String, Object> map = objectMapper.convertValue(message, Map.class);
            payload.putAll(map);
        } catch (Exception ex) {
            payload.put("raw", message.toString());
        }
        RawEventLog log = RawEventLog.builder()
                .id(UUID.randomUUID().toString())
                .eventId(message.getEventId())
                .eventType(eventType.name())
                .routingKey(routingKey)
                .orderId(message.getOrderId())
                .payload(payload)
                .receivedAt(Instant.now())
                .build();
        return rawEventLogRepository.save(log);
    }

    private void recordDuplicate(String eventId, OrderEventMessage message, String routingKey) {
        eventInboxRepository.findByEventId(eventId).ifPresent(existing -> {
            log.debug("Duplicated event ingest path eventId={}", eventId);
            existing.setStatus(EventStatus.DUPLICATED);
            existing.setUpdatedAt(Instant.now());
        });
    }

    private static String safeUpperRoutingKey(String s) {
        if (s == null) return "ORDER_CREATED";
        return s.replace('.', '_').toUpperCase();
    }
}
