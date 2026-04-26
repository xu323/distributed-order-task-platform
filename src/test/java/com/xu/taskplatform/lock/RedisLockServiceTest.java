package com.xu.taskplatform.lock;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;
import org.springframework.data.redis.core.script.RedisScript;

import java.time.Duration;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

@DisplayName("RedisLockService - 分散式鎖")
@ExtendWith(MockitoExtension.class)
class RedisLockServiceTest {

    @Mock private StringRedisTemplate redisTemplate;
    @Mock private ValueOperations<String, String> ops;

    private RedisLockService lockService;

    @BeforeEach
    void setUp() {
        lockService = new RedisLockService(redisTemplate);
        when(redisTemplate.opsForValue()).thenReturn(ops);
    }

    @Test
    @DisplayName("成功取得鎖時回傳非空 token")
    void acquireSuccess() {
        when(ops.setIfAbsent(eq("lock:t1"), anyString(), any(Duration.class))).thenReturn(true);
        String token = lockService.tryLock("t1", Duration.ofSeconds(5));
        assertThat(token).isNotNull();
    }

    @Test
    @DisplayName("無法取得鎖時回傳 null")
    void acquireFailure() {
        when(ops.setIfAbsent(anyString(), anyString(), any(Duration.class))).thenReturn(false);
        String token = lockService.tryLock("t1", Duration.ofSeconds(5));
        assertThat(token).isNull();
    }

    @Test
    @DisplayName("token 不符不會釋放鎖")
    void unlockWithWrongTokenReturnsFalse() {
        when(redisTemplate.execute(any(RedisScript.class), eq(List.of("lock:t1")), any()))
                .thenReturn(0L);
        boolean removed = lockService.unlock("t1", "wrong-token");
        assertThat(removed).isFalse();
    }
}
