package com.xu.taskplatform.common;

/**
 * 系統錯誤碼。
 * <p>命名規則：MODULE_KIND_DETAIL，例如 EVENT_DUPLICATE、TASK_NOT_FOUND。</p>
 */
public enum ErrorCode {

    // 通用
    BAD_REQUEST("通用：請求格式錯誤"),
    INTERNAL_ERROR("通用：系統內部錯誤"),
    VALIDATION_FAILED("通用：欄位驗證失敗"),
    RESOURCE_NOT_FOUND("通用：資源不存在"),

    // 事件
    EVENT_NOT_FOUND("事件不存在"),
    EVENT_DUPLICATE("事件已被處理過 (idempotency 命中)"),
    EVENT_PAYLOAD_INVALID("事件 payload 格式不合法"),

    // 任務
    TASK_NOT_FOUND("任務不存在"),
    TASK_INVALID_STATE("任務目前狀態不允許此操作"),
    TASK_LOCK_FAILED("無法取得任務分散式鎖"),
    TASK_EXECUTION_FAILED("任務執行失敗"),

    // 死信
    DEAD_LETTER_NOT_FOUND("死信訊息不存在"),
    DEAD_LETTER_REPROCESS_FAILED("死信訊息重新處理失敗"),

    // 通知
    NOTIFICATION_NOT_FOUND("通知不存在"),
    NOTIFICATION_DELIVERY_FAILED("通知遞送失敗"),

    // 對帳
    RECONCILIATION_RUN_FAILED("對帳流程執行失敗");

    private final String defaultMessage;

    ErrorCode(String defaultMessage) {
        this.defaultMessage = defaultMessage;
    }

    public String getDefaultMessage() {
        return defaultMessage;
    }
}
