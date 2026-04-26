package com.xu.taskplatform.notification;

import com.xu.taskplatform.common.enums.NotificationChannel;
import com.xu.taskplatform.config.AppProperties;
import com.xu.taskplatform.entity.Notification;
import com.xu.taskplatform.exception.BusinessException;
import com.xu.taskplatform.mapper.NotificationMapper;
import com.xu.taskplatform.repository.NotificationRepository;
import com.xu.taskplatform.repository.mongo.NotificationPayloadLogRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@DisplayName("NotificationService - mock 通知 + 模擬失敗")
@ExtendWith(MockitoExtension.class)
class NotificationServiceTest {

    @Mock private NotificationRepository notificationRepository;
    @Mock private NotificationPayloadLogRepository payloadLogRepository;
    @Mock private NotificationMapper notificationMapper;

    private final AppProperties appProperties = new AppProperties();

    private NotificationService service;

    @BeforeEach
    void setUp() {
        service = new NotificationService(notificationRepository, payloadLogRepository, notificationMapper, appProperties);
        when(notificationRepository.save(any(Notification.class)))
                .thenAnswer(inv -> inv.getArgument(0));
        when(payloadLogRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
    }

    @Test
    @DisplayName("failureRate=0 時應該成功")
    void successWhenFailureRateZero() {
        appProperties.getNotification().setFailureRate(0.0);
        Notification n = service.send(NotificationChannel.EMAIL, "task-1", "order-1",
                "user@example.com", "S", "C");
        assertThat(n.getStatus().name()).isEqualTo("SENT");
    }

    @Test
    @DisplayName("failureRate=1 時必定丟出 BusinessException")
    void failureWhenRateOne() {
        appProperties.getNotification().setFailureRate(1.0);
        assertThatThrownBy(() -> service.send(NotificationChannel.EMAIL, "task-1", "order-1",
                "user@example.com", "S", "C"))
                .isInstanceOf(BusinessException.class);
    }
}
