package com.xu.taskplatform.repository.mongo;

import com.xu.taskplatform.document.NotificationPayloadLog;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.Optional;

public interface NotificationPayloadLogRepository extends MongoRepository<NotificationPayloadLog, String> {
    Optional<NotificationPayloadLog> findByNotificationId(String notificationId);
}
