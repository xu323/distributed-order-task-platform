package com.xu.taskplatform.event;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.xu.taskplatform.dto.OrderEventMessage;
import com.xu.taskplatform.entity.EventInbox;
import com.xu.taskplatform.idempotency.IdempotencyService;
import com.xu.taskplatform.repository.EventInboxRepository;
import com.xu.taskplatform.repository.mongo.RawEventLogRepository;
import com.xu.taskplatform.task.TaskOrchestrator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@DisplayName("EventIngestService - 事件 ingest + idempotency")
@ExtendWith(MockitoExtension.class)
class EventConsumerTest {

    @Mock private IdempotencyService idempotencyService;
    @Mock private EventInboxRepository eventInboxRepository;
    @Mock private RawEventLogRepository rawEventLogRepository;
    @Mock private TaskOrchestrator taskOrchestrator;

    private EventIngestService service;

    @BeforeEach
    void setUp() {
        service = new EventIngestService(
                idempotencyService, eventInboxRepository, rawEventLogRepository,
                taskOrchestrator, new ObjectMapper());
    }

    @Test
    @DisplayName("idempotency 命中應回傳 DUPLICATED 且不寫 inbox")
    void duplicatedShouldShortCircuit() {
        OrderEventMessage msg = sample();
        when(idempotencyService.tryAcquire(msg.getEventId())).thenReturn(false);

        EventIngestService.IngestResult result = service.ingest(msg, "order.created");
        assertThat(result).isEqualTo(EventIngestService.IngestResult.DUPLICATED);
        verify(eventInboxRepository, never()).save(any(EventInbox.class));
    }

    @Test
    @DisplayName("沒有 eventId 應回傳 FAILED")
    void missingEventIdReturnsFailed() {
        OrderEventMessage msg = OrderEventMessage.builder().build();
        EventIngestService.IngestResult result = service.ingest(msg, "order.created");
        assertThat(result).isEqualTo(EventIngestService.IngestResult.FAILED);
    }

    private OrderEventMessage sample() {
        return OrderEventMessage.builder()
                .eventId(UUID.randomUUID().toString())
                .eventType("order.created")
                .orderId("o1")
                .userId("u1")
                .build();
    }
}
