package com.xu.taskplatform.repository;

import com.xu.taskplatform.entity.TaskAttempt;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.time.Instant;
import java.util.List;

public interface TaskAttemptRepository extends JpaRepository<TaskAttempt, Long> {

    List<TaskAttempt> findByTaskIdOrderByAttemptNoAsc(String taskId);

    @Query("select avg(a.durationMs) from TaskAttempt a where a.result = 'SUCCESS' and a.startedAt >= :from")
    Double averageDurationSince(Instant from);
}
