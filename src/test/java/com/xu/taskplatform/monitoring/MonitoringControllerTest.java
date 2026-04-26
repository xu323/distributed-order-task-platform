package com.xu.taskplatform.monitoring;

import com.xu.taskplatform.common.enums.DeadLetterStatus;
import com.xu.taskplatform.common.enums.EventStatus;
import com.xu.taskplatform.common.enums.TaskStatus;
import com.xu.taskplatform.dto.MonitoringSummaryDto;
import com.xu.taskplatform.notification.NotificationService;
import com.xu.taskplatform.repository.DeadLetterMessageRepository;
import com.xu.taskplatform.repository.EventInboxRepository;
import com.xu.taskplatform.repository.TaskAttemptRepository;
import com.xu.taskplatform.repository.TaskJobRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@DisplayName("MonitoringService - summary")
@ExtendWith(MockitoExtension.class)
class MonitoringControllerTest {

    @Mock private EventInboxRepository eventInboxRepository;
    @Mock private TaskJobRepository taskJobRepository;
    @Mock private DeadLetterMessageRepository deadLetterMessageRepository;
    @Mock private TaskAttemptRepository taskAttemptRepository;
    @Mock private NotificationService notificationService;

    private MonitoringService service;

    @BeforeEach
    void setUp() {
        service = new MonitoringService(eventInboxRepository, taskJobRepository,
                deadLetterMessageRepository, taskAttemptRepository, notificationService);
    }

    @Test
    @DisplayName("summary 帶回所有指標")
    void summaryAggregates() {
        when(eventInboxRepository.count()).thenReturn(100L);
        when(eventInboxRepository.countByStatus(EventStatus.PROCESSED)).thenReturn(80L);
        when(eventInboxRepository.countByStatus(EventStatus.DUPLICATED)).thenReturn(15L);
        when(eventInboxRepository.countByStatus(EventStatus.FAILED)).thenReturn(5L);
        when(taskJobRepository.countByStatus(TaskStatus.PENDING)).thenReturn(3L);
        when(taskJobRepository.countByStatus(TaskStatus.RUNNING)).thenReturn(1L);
        when(taskJobRepository.countByStatus(TaskStatus.SUCCESS)).thenReturn(70L);
        when(taskJobRepository.countByStatus(TaskStatus.FAILED)).thenReturn(2L);
        when(taskJobRepository.countByStatus(TaskStatus.RETRYING)).thenReturn(4L);
        when(deadLetterMessageRepository.countByStatus(DeadLetterStatus.OPEN)).thenReturn(1L);
        when(taskAttemptRepository.averageDurationSince(any(Instant.class))).thenReturn(123.4);
        when(notificationService.getSuccessRate()).thenReturn(0.9);

        MonitoringSummaryDto dto = service.summary();
        assertThat(dto.getTotalEvents()).isEqualTo(100L);
        assertThat(dto.getProcessedEvents()).isEqualTo(80L);
        assertThat(dto.getNotificationSuccessRate()).isEqualTo(0.9);
        assertThat(dto.getAverageProcessingTimeMs()).isEqualTo(123.4);
    }
}
