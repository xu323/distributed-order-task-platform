package com.xu.taskplatform.common.enums;

/**
 * 任務狀態。
 */
public enum TaskStatus {
    PENDING,
    RUNNING,
    SUCCESS,
    FAILED,
    RETRYING,
    DEAD_LETTER,
    CANCELLED
}
