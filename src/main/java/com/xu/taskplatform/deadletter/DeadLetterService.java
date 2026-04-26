package com.xu.taskplatform.deadletter;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.xu.taskplatform.common.ErrorCode;
import com.xu.taskplatform.common.enums.DeadLetterStatus;
import com.xu.taskplatform.config.AppProperties;
import com.xu.taskplatform.document.ErrorLog;
import com.xu.taskplatform.dto.OrderEventMessage;
import com.xu.taskplatform.entity.DeadLetterMessage;
import com.xu.taskplatform.event.EventIngestService;
import com.xu.taskplatform.exception.BusinessException;
import com.xu.taskplatform.exception.ResourceNotFoundException;
import com.xu.taskplatform.repository.DeadLetterMessageRepository;
import com.xu.taskplatform.repository.mongo.ErrorLogRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * 死信訊息管理：
 * <ul>
 *   <li>從 dead letter queue 收到失敗訊息時 -> 寫入 dead_letter_messages</li>
 *   <li>提供 reprocess API：從表中拉出並重新發回主 exchange</li>
 *   <li>整合 ErrorLog (Mongo)</li>
 * </ul>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class DeadLetterService {

    private final DeadLetterMessageRepository deadLetterMessageRepository;
    private final ErrorLogRepository errorLogRepository;
    private final RabbitTemplate rabbitTemplate;
    private final ObjectMapper objectMapper;
    private final AppProperties appProperties;

    @Transactional
    public DeadLetterMessage recordFromMessage(Message rawMessage) {
        try {
            String body = new String(rawMessage.getBody(), StandardCharsets.UTF_8);
            String routingKey = rawMessage.getMessageProperties().getReceivedRoutingKey();
            String eventId = headerString(rawMessage, "eventId");
            String eventType = headerString(rawMessage, "eventType");
            String failureReason = extractFailureReason(rawMessage);

            DeadLetterMessage dl = DeadLetterMessage.builder()
                    .dlId(UUID.randomUUID().toString())
                    .eventId(eventId)
                    .eventType(eventType)
                    .originalRoutingKey(routingKey)
                    .originalQueue(rawMessage.getMessageProperties().getConsumerQueue())
                    .payload(body)
                    .failureReason(failureReason)
                    .status(DeadLetterStatus.OPEN)
                    .receivedAt(Instant.now())
                    .build();
            DeadLetterMessage saved = deadLetterMessageRepository.save(dl);

            errorLogRepository.save(ErrorLog.builder()
                    .id(UUID.randomUUID().toString())
                    .source("DLQ")
                    .eventId(eventId)
                    .errorType("DEAD_LETTER")
                    .message(failureReason)
                    .recordedAt(Instant.now())
                    .build());

            log.warn("Dead letter recorded dlId={} eventId={} routingKey={} reason={}",
                    saved.getDlId(), eventId, routingKey, failureReason);
            return saved;
        } catch (Exception ex) {
            log.error("Failed to record dead letter", ex);
            throw ex;
        }
    }

    @Transactional
    public DeadLetterMessage reprocess(String dlId) {
        DeadLetterMessage dl = deadLetterMessageRepository.findByDlId(dlId)
                .orElseThrow(() -> new ResourceNotFoundException(ErrorCode.DEAD_LETTER_NOT_FOUND, "找不到死信 " + dlId));
        if (dl.getStatus() != DeadLetterStatus.OPEN) {
            throw new BusinessException(ErrorCode.DEAD_LETTER_REPROCESS_FAILED, "目前狀態不允許重新處理: " + dl.getStatus());
        }
        try {
            OrderEventMessage msg = objectMapper.readValue(dl.getPayload(), OrderEventMessage.class);
            String routingKey = dl.getOriginalRoutingKey() != null ? dl.getOriginalRoutingKey() : msg.getEventType();
            rabbitTemplate.convertAndSend(appProperties.getRabbit().getExchange(), routingKey, msg, m -> {
                m.getMessageProperties().setMessageId(msg.getEventId());
                m.getMessageProperties().setHeader("eventId", msg.getEventId());
                m.getMessageProperties().setHeader("eventType", msg.getEventType());
                m.getMessageProperties().setHeader("reprocessedFromDl", dl.getDlId());
                return m;
            });
            dl.setStatus(DeadLetterStatus.REPROCESSED);
            dl.setReprocessedAt(Instant.now());
            return deadLetterMessageRepository.save(dl);
        } catch (Exception ex) {
            log.error("Reprocess dead letter failed dlId={}", dlId, ex);
            throw new BusinessException(ErrorCode.DEAD_LETTER_REPROCESS_FAILED, "重新處理失敗: " + ex.getMessage(), ex);
        }
    }

    public long countOpen() {
        return deadLetterMessageRepository.countByStatus(DeadLetterStatus.OPEN);
    }

    private static String headerString(Message m, String name) {
        Object v = m.getMessageProperties().getHeaders().get(name);
        return v != null ? v.toString() : null;
    }

    @SuppressWarnings("unchecked")
    private static String extractFailureReason(Message m) {
        Object xDeath = m.getMessageProperties().getHeaders().get("x-death");
        if (xDeath instanceof List<?> list && !list.isEmpty()) {
            Object first = list.get(0);
            if (first instanceof Map<?, ?> map) {
                Object reason = map.get("reason");
                if (reason != null) return reason.toString();
            }
        }
        return "unknown";
    }
}
