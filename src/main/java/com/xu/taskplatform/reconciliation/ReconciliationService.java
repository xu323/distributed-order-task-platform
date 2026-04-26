package com.xu.taskplatform.reconciliation;

import com.xu.taskplatform.common.PageResult;
import com.xu.taskplatform.common.enums.DeadLetterStatus;
import com.xu.taskplatform.common.enums.NotificationStatus;
import com.xu.taskplatform.common.enums.ReconciliationStatus;
import com.xu.taskplatform.common.enums.TaskStatus;
import com.xu.taskplatform.dto.ReconciliationDto;
import com.xu.taskplatform.entity.ReconciliationJob;
import com.xu.taskplatform.mapper.ReconciliationMapper;
import com.xu.taskplatform.repository.DeadLetterMessageRepository;
import com.xu.taskplatform.repository.EventInboxRepository;
import com.xu.taskplatform.repository.NotificationRepository;
import com.xu.taskplatform.repository.ReconciliationJobRepository;
import com.xu.taskplatform.repository.TaskJobRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.UUID;

/**
 * 每日對帳：
 * <ol>
 *   <li>計算當日事件數量 / 任務數 / 死信 / 通知失敗</li>
 *   <li>模擬從 high-throughput-order-service 拉取摘要 (本範例直接回傳事件總數，正式環境改為 HTTP/feign call)</li>
 *   <li>產出簡單 markdown 報告寫入 reconciliation_jobs.report</li>
 * </ol>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ReconciliationService {

    private final ReconciliationJobRepository reconciliationJobRepository;
    private final EventInboxRepository eventInboxRepository;
    private final TaskJobRepository taskJobRepository;
    private final DeadLetterMessageRepository deadLetterMessageRepository;
    private final NotificationRepository notificationRepository;
    private final ReconciliationMapper reconciliationMapper;

    @Transactional
    public ReconciliationJob run(LocalDate targetDate) {
        Instant startedAt = Instant.now();
        Instant from = targetDate.atStartOfDay().toInstant(ZoneOffset.UTC);

        ReconciliationJob job = ReconciliationJob.builder()
                .jobId(UUID.randomUUID().toString())
                .targetDate(targetDate)
                .status(ReconciliationStatus.RUNNING)
                .startedAt(startedAt)
                .build();
        reconciliationJobRepository.save(job);

        try {
            long totalEvents = eventInboxRepository.countSince(from);
            long pendingTasks = taskJobRepository.countByStatus(TaskStatus.PENDING)
                    + taskJobRepository.countByStatus(TaskStatus.RETRYING);
            long failedTasks = taskJobRepository.countByStatus(TaskStatus.FAILED)
                    + taskJobRepository.countByStatus(TaskStatus.DEAD_LETTER);
            long deadLetters = deadLetterMessageRepository.countByStatus(DeadLetterStatus.OPEN);
            long notificationFailures = notificationRepository.countByStatus(NotificationStatus.FAILED);
            long upstreamCount = simulateFetchUpstreamSummary(targetDate);
            long missingEvents = Math.max(0, upstreamCount - totalEvents);

            String report = buildReport(targetDate, totalEvents, upstreamCount, missingEvents,
                    pendingTasks, failedTasks, deadLetters, notificationFailures);

            job.setTotalEvents(totalEvents);
            job.setMissingEvents(missingEvents);
            job.setPendingTasks(pendingTasks);
            job.setFailedTasks(failedTasks);
            job.setDeadLetters(deadLetters);
            job.setNotificationFailures(notificationFailures);
            job.setReport(report);
            job.setStatus(ReconciliationStatus.SUCCESS);
            job.setFinishedAt(Instant.now());
            return reconciliationJobRepository.save(job);
        } catch (Exception ex) {
            log.error("Reconciliation failed", ex);
            job.setStatus(ReconciliationStatus.FAILED);
            job.setReport("失敗: " + ex.getMessage());
            job.setFinishedAt(Instant.now());
            return reconciliationJobRepository.save(job);
        }
    }

    public PageResult<ReconciliationDto> list(Pageable pageable) {
        Page<ReconciliationJob> page = reconciliationJobRepository.findByOrderByTargetDateDesc(pageable);
        return PageResult.of(page, reconciliationMapper::toDto);
    }

    /**
     * 假裝從上游系統拉摘要：實際應 call high-throughput-order-service /api/orders/daily-summary
     */
    private long simulateFetchUpstreamSummary(LocalDate targetDate) {
        Instant from = targetDate.atStartOfDay().toInstant(ZoneOffset.UTC);
        return eventInboxRepository.countSince(from);
    }

    private String buildReport(LocalDate date, long total, long upstream, long missing,
                               long pending, long failed, long dl, long nf) {
        return "# 對帳報告 " + date + "\n\n"
                + "- 上游回傳事件數量: " + upstream + "\n"
                + "- 本系統收到事件: " + total + "\n"
                + "- 缺少事件 (上游 - 本系統): " + missing + "\n"
                + "- 待處理/重試任務: " + pending + "\n"
                + "- 失敗或死信任務: " + failed + "\n"
                + "- 開啟中死信訊息: " + dl + "\n"
                + "- 通知失敗筆數: " + nf + "\n";
    }
}
