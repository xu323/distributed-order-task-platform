package com.xu.taskplatform.repository;

import com.xu.taskplatform.entity.WorkerLock;
import org.springframework.data.jpa.repository.JpaRepository;

public interface WorkerLockRepository extends JpaRepository<WorkerLock, String> {
}
