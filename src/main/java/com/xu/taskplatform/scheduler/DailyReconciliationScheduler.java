package com.xu.taskplatform.scheduler;

import com.xu.taskplatform.reconciliation.ReconciliationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDate;

/**
 * 每日對帳：預設每天 02:30 執行 (UTC)。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class DailyReconciliationScheduler {

    private final ReconciliationService reconciliationService;

    @Scheduled(cron = "${app.scheduler.daily-reconciliation-cron:0 30 2 * * *}", zone = "UTC")
    public void runDaily() {
        LocalDate yesterday = LocalDate.now().minusDays(1);
        log.info("Starting daily reconciliation for {}", yesterday);
        reconciliationService.run(yesterday);
    }
}
