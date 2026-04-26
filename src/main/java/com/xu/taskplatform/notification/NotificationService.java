package com.xu.taskplatform.notification;

import com.xu.taskplatform.common.ErrorCode;
import com.xu.taskplatform.common.PageResult;
import com.xu.taskplatform.common.enums.NotificationChannel;
import com.xu.taskplatform.common.enums.NotificationStatus;
import com.xu.taskplatform.config.AppProperties;
import com.xu.taskplatform.document.NotificationPayloadLog;
import com.xu.taskplatform.dto.NotificationDto;
import com.xu.taskplatform.entity.Notification;
import com.xu.taskplatform.exception.BusinessException;
import com.xu.taskplatform.mapper.NotificationMapper;
import com.xu.taskplatform.repository.NotificationRepository;
import com.xu.taskplatform.repository.mongo.NotificationPayloadLogRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Mock 通知服務：不真的寄信，但完整紀錄發送內容、結果、失敗原因。
 * 失敗率可由 AppProperties.notification.failureRate 控制 (測試/demo 用)。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class NotificationService {

    private final NotificationRepository notificationRepository;
    private final NotificationPayloadLogRepository payloadLogRepository;
    private final NotificationMapper notificationMapper;
    private final AppProperties appProperties;

    @Transactional
    public Notification send(NotificationChannel channel, String taskId, String orderId,
                             String recipient, String subject, String content) {
        String notificationId = UUID.randomUUID().toString();
        boolean simulateFailure = simulateFailure();

        Notification notification = Notification.builder()
                .notificationId(notificationId)
                .taskId(taskId)
                .orderId(orderId)
                .channel(channel)
                .recipient(recipient)
                .subject(subject)
                .content(content)
                .status(NotificationStatus.PENDING)
                .attemptCount(1)
                .build();
        notificationRepository.save(notification);

        Map<String, Object> meta = new HashMap<>();
        meta.put("simulated", true);
        meta.put("channel", channel.name());

        NotificationPayloadLog logDoc = NotificationPayloadLog.builder()
                .id(UUID.randomUUID().toString())
                .notificationId(notificationId)
                .taskId(taskId)
                .channel(channel.name())
                .recipient(recipient)
                .subject(subject)
                .body(content)
                .metadata(meta)
                .recordedAt(Instant.now())
                .build();

        if (simulateFailure) {
            notification.setStatus(NotificationStatus.FAILED);
            notification.setErrorMessage("模擬失敗 (failureRate=" + appProperties.getNotification().getFailureRate() + ")");
            logDoc.setStatus(NotificationStatus.FAILED.name());
            logDoc.setErrorMessage(notification.getErrorMessage());
            payloadLogRepository.save(logDoc);
            notification.setLogId(logDoc.getId());
            notificationRepository.save(notification);
            log.warn("Notification SIMULATED FAILURE notificationId={} channel={}", notificationId, channel);
            throw new BusinessException(ErrorCode.NOTIFICATION_DELIVERY_FAILED, notification.getErrorMessage());
        }

        notification.setStatus(NotificationStatus.SENT);
        logDoc.setStatus(NotificationStatus.SENT.name());
        payloadLogRepository.save(logDoc);
        notification.setLogId(logDoc.getId());
        notificationRepository.save(notification);
        log.info("Notification SENT notificationId={} channel={} recipient={}", notificationId, channel, recipient);
        return notification;
    }

    public PageResult<NotificationDto> list(NotificationStatus status, Pageable pageable) {
        Page<Notification> page = (status != null)
                ? notificationRepository.findByStatus(status, pageable)
                : notificationRepository.findAll(pageable);
        return PageResult.of(page, notificationMapper::toDto);
    }

    @Transactional
    public void setSimulatedFailureRate(double rate) {
        if (rate < 0 || rate > 1) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "failureRate 必須在 0~1 之間");
        }
        appProperties.getNotification().setFailureRate(rate);
        log.info("Notification failureRate updated to {}", rate);
    }

    public double getSuccessRate() {
        long total = notificationRepository.count();
        if (total == 0) return 1.0;
        long sent = notificationRepository.countByStatus(NotificationStatus.SENT);
        return (double) sent / total;
    }

    public long countByStatus(NotificationStatus status) {
        return notificationRepository.countByStatus(status);
    }

    private boolean simulateFailure() {
        double rate = appProperties.getNotification().getFailureRate();
        return rate > 0 && ThreadLocalRandom.current().nextDouble() < rate;
    }
}
