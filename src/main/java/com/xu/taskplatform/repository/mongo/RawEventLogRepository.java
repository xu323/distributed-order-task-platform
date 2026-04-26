package com.xu.taskplatform.repository.mongo;

import com.xu.taskplatform.document.RawEventLog;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.Optional;

public interface RawEventLogRepository extends MongoRepository<RawEventLog, String> {
    Optional<RawEventLog> findByEventId(String eventId);
}
