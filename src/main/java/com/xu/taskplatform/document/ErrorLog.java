package com.xu.taskplatform.document;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Field;

import java.time.Instant;

@org.springframework.data.mongodb.core.mapping.Document(collection = "error_logs")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ErrorLog {

    @Id
    private String id;

    @Indexed
    @Field("source")
    private String source;

    @Field("event_id")
    private String eventId;

    @Field("task_id")
    private String taskId;

    @Field("error_type")
    private String errorType;

    @Field("message")
    private String message;

    @Field("stack_trace")
    private String stackTrace;

    @Indexed
    @Field("recorded_at")
    private Instant recordedAt;
}
