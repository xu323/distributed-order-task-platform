package com.xu.taskplatform.repository.mongo;

import com.xu.taskplatform.document.ErrorLog;
import org.springframework.data.mongodb.repository.MongoRepository;

public interface ErrorLogRepository extends MongoRepository<ErrorLog, String> {
}
