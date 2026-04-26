package com.xu.taskplatform;

import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;

/**
 * Spring context smoke test。<br>
 * 預設停用，因為 CI 沒有 MySQL/Mongo/Redis/Rabbit。<br>
 * 本機可移除 @Disabled 來啟動完整 context (請先確保 docker-compose up)。
 */
@Disabled("需要外部服務 (MySQL / Mongo / Redis / RabbitMQ)，預設不在 CI 啟動")
class TaskPlatformApplicationTests {

    @Test
    void contextLoads() {
    }
}
