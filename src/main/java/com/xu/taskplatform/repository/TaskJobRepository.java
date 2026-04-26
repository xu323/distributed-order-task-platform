package com.xu.taskplatform.repository;

import com.xu.taskplatform.common.enums.TaskStatus;
import com.xu.taskplatform.entity.TaskJob;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface TaskJobRepository extends JpaRepository<TaskJob, Long> {

    Optional<TaskJob> findByTaskId(String taskId);

    Page<TaskJob> findByStatus(TaskStatus status, Pageable pageable);

    long countByStatus(TaskStatus status);

    List<TaskJob> findTop50ByStatusOrderByCreatedAtAsc(TaskStatus status);

    @Query("select t from TaskJob t where t.status = :status and (t.nextRunAt is null or t.nextRunAt <= :now)")
    List<TaskJob> findRunnable(TaskStatus status, Instant now, Pageable pageable);

    @Query("select avg(coalesce(t.attemptCount,0)) from TaskJob t where t.status = com.xu.taskplatform.common.enums.TaskStatus.SUCCESS")
    Double averageAttemptsForSuccess();
}
