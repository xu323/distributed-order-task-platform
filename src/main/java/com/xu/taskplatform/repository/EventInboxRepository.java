package com.xu.taskplatform.repository;

import com.xu.taskplatform.common.enums.EventStatus;
import com.xu.taskplatform.common.enums.EventType;
import com.xu.taskplatform.entity.EventInbox;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.time.Instant;
import java.util.Optional;

public interface EventInboxRepository extends JpaRepository<EventInbox, Long> {

    Optional<EventInbox> findByEventId(String eventId);

    boolean existsByEventId(String eventId);

    Page<EventInbox> findByStatus(EventStatus status, Pageable pageable);

    Page<EventInbox> findByEventType(EventType eventType, Pageable pageable);

    long countByStatus(EventStatus status);

    @Query("select count(e) from EventInbox e where e.receivedAt >= :from")
    long countSince(Instant from);
}
