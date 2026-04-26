package com.xu.taskplatform.idempotency;

import com.xu.taskplatform.config.AppProperties;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;

/**
 * 事件去重服務 (第一層 - Redis SETNX)。
 * <p>使用 Redis 的 SET NX 語意：只有當 key 不存在時才會 set，回傳 true 表示首次處理；false 表示重複。</p>
 * <p>第二層保護是 MySQL event_inbox.event_id 的 unique index。</p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class IdempotencyService {

    private static final String KEY_PREFIX = "idem:event:";

    private final StringRedisTemplate stringRedisTemplate;
    private final AppProperties appProperties;

    /**
     * 嘗試標記某個 eventId 已被處理。
     * @return true = 第一次看到 (應繼續處理)；false = 已處理過 (應跳過)
     */
    public boolean tryAcquire(String eventId) {
        if (eventId == null || eventId.isBlank()) {
            throw new IllegalArgumentException("eventId 不可為空");
        }
        String key = KEY_PREFIX + eventId;
        Duration ttl = Duration.ofSeconds(appProperties.getIdempotency().getTtlSeconds());
        Boolean firstTime = stringRedisTemplate.opsForValue()
                .setIfAbsent(key, "1", ttl);
        boolean acquired = Boolean.TRUE.equals(firstTime);
        if (!acquired) {
            log.debug("Idempotency hit for eventId={}", eventId);
        }
        return acquired;
    }

    /**
     * 釋放 idempotency 鎖 (僅在處理失敗、需要重試時使用)。
     */
    public void release(String eventId) {
        if (eventId == null || eventId.isBlank()) {
            return;
        }
        stringRedisTemplate.delete(KEY_PREFIX + eventId);
    }

    /**
     * 查詢某個 eventId 是否已標記為處理過。
     */
    public boolean isProcessed(String eventId) {
        if (eventId == null || eventId.isBlank()) {
            return false;
        }
        return Boolean.TRUE.equals(stringRedisTemplate.hasKey(KEY_PREFIX + eventId));
    }
}
