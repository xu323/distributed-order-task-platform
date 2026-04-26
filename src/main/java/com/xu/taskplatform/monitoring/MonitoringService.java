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
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.LinkedHashMap;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class MonitoringService {

    private final EventInboxRepository eventInboxRepository;
    private final TaskJobRepository taskJobRepository;
    private final DeadLetterMessageRepository deadLetterMessageRepository;
    private final TaskAttemptRepository taskAttemptRepository;
    private final NotificationService notificationService;

    public MonitoringSummaryDto summary() {
        long totalEvents = eventInboxRepository.count();
        long processed = eventInboxRepository.countByStatus(EventStatus.PROCESSED);
        long duplicated = eventInboxRepository.countByStatus(EventStatus.DUPLICATED);
        long failed = eventInboxRepository.countByStatus(EventStatus.FAILED);

        Double avg = taskAttemptRepository.averageDurationSince(Instant.now().minus(24, ChronoUnit.HOURS));

        return MonitoringSummaryDto.builder()
                .totalEvents(totalEvents)
                .processedEvents(processed)
                .duplicatedEvents(duplicated)
                .failedEvents(failed)
                .pendingTasks(taskJobRepository.countByStatus(TaskStatus.PENDING))
                .runningTasks(taskJobRepository.countByStatus(TaskStatus.RUNNING))
                .successTasks(taskJobRepository.countByStatus(TaskStatus.SUCCESS))
                .failedTasks(taskJobRepository.countByStatus(TaskStatus.FAILED))
                .retryingTasks(taskJobRepository.countByStatus(TaskStatus.RETRYING))
                .deadLetterCount(deadLetterMessageRepository.countByStatus(DeadLetterStatus.OPEN))
                .averageProcessingTimeMs(avg != null ? avg : 0.0)
                .notificationSuccessRate(notificationService.getSuccessRate())
                .build();
    }

    public Map<String, Long> throughput() {
        Map<String, Long> map = new LinkedHashMap<>();
        Instant since1h = Instant.now().minus(1, ChronoUnit.HOURS);
        Instant since24h = Instant.now().minus(24, ChronoUnit.HOURS);
        map.put("eventsLast1h", eventInboxRepository.countSince(since1h));
        map.put("eventsLast24h", eventInboxRepository.countSince(since24h));
        map.put("totalTasks", taskJobRepository.count());
        map.put("totalDeadLetters", deadLetterMessageRepository.count());
        return map;
    }
}
