package com.xu.taskplatform.task;

import com.xu.taskplatform.common.ErrorCode;
import com.xu.taskplatform.exception.BusinessException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Slf4j
@Component
public class TaskExecutorRegistry {

    private final Map<String, TaskExecutor> registry = new HashMap<>();

    public TaskExecutorRegistry(List<TaskExecutor> executors) {
        for (TaskExecutor exec : executors) {
            registry.put(exec.supports(), exec);
            log.info("Registered TaskExecutor for {}", exec.supports());
        }
    }

    public TaskExecutor get(String taskType) {
        TaskExecutor exec = registry.get(taskType);
        if (exec == null) {
            throw new BusinessException(ErrorCode.TASK_EXECUTION_FAILED, "未註冊的任務類型: " + taskType);
        }
        return exec;
    }
}
