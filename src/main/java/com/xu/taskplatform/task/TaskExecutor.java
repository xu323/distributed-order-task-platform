package com.xu.taskplatform.task;

import com.xu.taskplatform.entity.TaskJob;

/**
 * 任務實作者契約。每個 TaskType 應提供一個 executor。
 */
public interface TaskExecutor {

    /**
     * 對應的 TaskType (比對使用 enum.name())
     */
    String supports();

    /**
     * 執行任務。實作必須是 idempotent 並可重試。
     */
    void execute(TaskJob job) throws Exception;
}
