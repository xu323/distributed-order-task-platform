package com.xu.taskplatform.repository;

import com.xu.taskplatform.entity.ReconciliationJob;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.Optional;

public interface ReconciliationJobRepository extends JpaRepository<ReconciliationJob, Long> {

    Optional<ReconciliationJob> findByJobId(String jobId);

    Page<ReconciliationJob> findByOrderByTargetDateDesc(Pageable pageable);

    Optional<ReconciliationJob> findFirstByTargetDateOrderByCreatedAtDesc(LocalDate targetDate);
}
