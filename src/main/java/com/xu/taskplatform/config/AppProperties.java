package com.xu.taskplatform.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

import java.util.HashMap;
import java.util.Map;

/**
 * 集中管理應用層自訂參數。對應 application.yml 中的 app.* 區塊。
 */
@Data
@Configuration
@ConfigurationProperties(prefix = "app")
public class AppProperties {

    private Task task = new Task();
    private Idempotency idempotency = new Idempotency();
    private Lock lock = new Lock();
    private Notification notification = new Notification();
    private Rabbit rabbit = new Rabbit();

    @Data
    public static class Task {
        private Retry retry = new Retry();
        private Pool pool = new Pool();

        @Data
        public static class Retry {
            private int maxAttempts = 3;
            private long initialIntervalMs = 2000;
            private double multiplier = 2.0;
        }

        @Data
        public static class Pool {
            private int coreSize = 4;
            private int maxSize = 16;
            private int queueCapacity = 200;
            private String threadNamePrefix = "task-worker-";
        }
    }

    @Data
    public static class Idempotency {
        private long ttlSeconds = 86400;
    }

    @Data
    public static class Lock {
        private long taskTtlSeconds = 30;
    }

    @Data
    public static class Notification {
        /**
         * 模擬通知失敗率，0.0 ~ 1.0。預設 0 表示不模擬失敗。
         */
        private double failureRate = 0.0;
    }

    @Data
    public static class Rabbit {
        private String exchange = "order.events.exchange";
        private String dlxExchange = "order.events.dlx";
        private String retryExchange = "order.events.retry";
        private Map<String, String> queues = new HashMap<>();
        private Map<String, String> routingKeys = new HashMap<>();
    }
}
