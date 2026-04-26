package com.xu.taskplatform.document;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Field;

import java.time.Instant;
import java.util.Map;

@org.springframework.data.mongodb.core.mapping.Document(collection = "notification_payload_logs")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class NotificationPayloadLog {

    @Id
    private String id;

    @Indexed
    @Field("notification_id")
    private String notificationId;

    @Field("task_id")
    private String taskId;

    @Field("channel")
    private String channel;

    @Field("recipient")
    private String recipient;

    @Field("subject")
    private String subject;

    @Field("body")
    private String body;

    @Field("status")
    private String status;

    @Field("error_message")
    private String errorMessage;

    @Field("metadata")
    private Map<String, Object> metadata;

    @Indexed
    @Field("recorded_at")
    private Instant recordedAt;
}
