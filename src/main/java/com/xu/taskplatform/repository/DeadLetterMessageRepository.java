package com.xu.taskplatform.repository;

import com.xu.taskplatform.common.enums.DeadLetterStatus;
import com.xu.taskplatform.entity.DeadLetterMessage;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface DeadLetterMessageRepository extends JpaRepository<DeadLetterMessage, Long> {

    Optional<DeadLetterMessage> findByDlId(String dlId);

    Page<DeadLetterMessage> findByStatus(DeadLetterStatus status, Pageable pageable);

    long countByStatus(DeadLetterStatus status);
}
