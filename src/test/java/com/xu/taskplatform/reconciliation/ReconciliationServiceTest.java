package com.xu.taskplatform.reconciliation;

import com.xu.taskplatform.common.enums.DeadLetterStatus;
import com.xu.taskplatform.common.enums.NotificationStatus;
import com.xu.taskplatform.common.enums.ReconciliationStatus;
import com.xu.taskplatform.common.enums.TaskStatus;
import com.xu.taskplatform.entity.ReconciliationJob;
import com.xu.taskplatform.mapper.ReconciliationMapper;
import com.xu.taskplatform.repository.DeadLetterMessageRepository;
import com.xu.taskplatform.repository.EventInboxRepository;
import com.xu.taskplatform.repository.NotificationRepository;
import com.xu.taskplatform.repository.ReconciliationJobRepository;
import com.xu.taskplatform.repository.TaskJobRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@DisplayName("ReconciliationService - 對帳")
@ExtendWith(MockitoExtension.class)
class ReconciliationServiceTest {

    @Mock private ReconciliationJobRepository reconciliationJobRepository;
    @Mock private EventInboxRepository eventInboxRepository;
    @Mock private TaskJobRepository taskJobRepository;
    @Mock private DeadLetterMessageRepository deadLetterMessageRepository;
    @Mock private NotificationRepository notificationRepository;
    @Mock private ReconciliationMapper reconciliationMapper;

    private ReconciliationService service;

    @BeforeEach
    void setUp() {
        service = new ReconciliationService(reconciliationJobRepository, eventInboxRepository,
                taskJobRepository, deadLetterMessageRepository, notificationRepository,
                reconciliationMapper);
        when(reconciliationJobRepository.save(any(ReconciliationJob.class)))
                .thenAnswer(inv -> inv.getArgument(0));
    }

    @Test
    @DisplayName("跑完應該回傳 SUCCESS 且 report 不為空")
    void runShouldProduceReport() {
        when(eventInboxRepository.countSince(any(Instant.class))).thenReturn(10L);
        when(taskJobRepository.countByStatus(TaskStatus.PENDING)).thenReturn(2L);
        when(taskJobRepository.countByStatus(TaskStatus.RETRYING)).thenReturn(1L);
        when(taskJobRepository.countByStatus(TaskStatus.FAILED)).thenReturn(0L);
        when(taskJobRepository.countByStatus(TaskStatus.DEAD_LETTER)).thenReturn(0L);
        when(deadLetterMessageRepository.countByStatus(DeadLetterStatus.OPEN)).thenReturn(0L);
        when(notificationRepository.countByStatus(NotificationStatus.FAILED)).thenReturn(0L);

        ReconciliationJob job = service.run(LocalDate.now().minusDays(1));
        assertThat(job.getStatus()).isEqualTo(ReconciliationStatus.SUCCESS);
        assertThat(job.getReport()).isNotBlank();
    }
}
