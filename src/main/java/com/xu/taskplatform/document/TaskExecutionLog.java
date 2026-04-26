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

@org.springframework.data.mongodb.core.mapping.Document(collection = "task_execution_logs")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class TaskExecutionLog {

    @Id
    private String id;

    @Indexed
    @Field("task_id")
    private String taskId;

    @Field("task_type")
    private String taskType;

    @Indexed
    @Field("order_id")
    private String orderId;

    @Field("attempt_no")
    private int attemptNo;

    @Field("status")
    private String status;

    @Field("worker_id")
    private String workerId;

    @Field("duration_ms")
    private Long durationMs;

    @Field("error_message")
    private String errorMessage;

    @Field("context")
    private Map<String, Object> context;

    @Indexed
    @Field("recorded_at")
    private Instant recordedAt;
}
