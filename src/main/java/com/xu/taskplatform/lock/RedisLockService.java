package com.xu.taskplatform.lock;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.Collections;
import java.util.UUID;
import java.util.function.Supplier;

/**
 * 簡易分散式鎖：基於 Redis SET NX EX。
 * <p>持鎖者帶 token 進來，釋放時用 Lua 腳本比對 token 才會刪除，避免誤刪別人的鎖。</p>
 * <p>Lock TTL 是必要的：如果持鎖者掛掉、沒有手動釋放，TTL 到期後鎖會自動失效，避免死鎖。</p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class RedisLockService {

    private static final String KEY_PREFIX = "lock:";

    private static final String UNLOCK_LUA =
            "if redis.call('get', KEYS[1]) == ARGV[1] then " +
                    "return redis.call('del', KEYS[1]) " +
                    "else return 0 end";

    private final StringRedisTemplate stringRedisTemplate;

    /**
     * 嘗試加鎖。
     * @return 成功時回傳 token；失敗時回傳 null
     */
    public String tryLock(String key, Duration ttl) {
        String token = UUID.randomUUID().toString();
        Boolean ok = stringRedisTemplate.opsForValue()
                .setIfAbsent(KEY_PREFIX + key, token, ttl);
        if (Boolean.TRUE.equals(ok)) {
            log.debug("Lock acquired key={} token={}", key, token);
            return token;
        }
        log.debug("Lock acquire failed key={}", key);
        return null;
    }

    /**
     * 釋放鎖 (token 比對成功才釋放)。
     */
    public boolean unlock(String key, String token) {
        if (token == null) return false;
        DefaultRedisScript<Long> script = new DefaultRedisScript<>(UNLOCK_LUA, Long.class);
        Long result = stringRedisTemplate.execute(
                script, Collections.singletonList(KEY_PREFIX + key), token);
        boolean removed = result != null && result == 1L;
        log.debug("Lock release key={} removed={}", key, removed);
        return removed;
    }

    /**
     * 包裝持鎖執行：若取不到鎖回傳 null。
     */
    public <T> T withLock(String key, Duration ttl, Supplier<T> action) {
        String token = tryLock(key, ttl);
        if (token == null) return null;
        try {
            return action.get();
        } finally {
            unlock(key, token);
        }
    }
}
