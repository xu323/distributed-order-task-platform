package com.xu.taskplatform.repository.mongo;

import com.xu.taskplatform.document.TaskExecutionLog;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;

public interface TaskExecutionLogRepository extends MongoRepository<TaskExecutionLog, String> {
    List<TaskExecutionLog> findByTaskIdOrderByRecordedAtAsc(String taskId);
}
