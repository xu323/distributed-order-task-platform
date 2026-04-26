package com.xu.taskplatform.idempotency;

import com.xu.taskplatform.config.AppProperties;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;

import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@DisplayName("IdempotencyService - Redis SETNX 防重複")
@ExtendWith(MockitoExtension.class)
class IdempotencyServiceTest {

    @Mock private StringRedisTemplate redisTemplate;
    @Mock private ValueOperations<String, String> ops;

    private final AppProperties appProperties = new AppProperties();

    private IdempotencyService idempotencyService;

    @BeforeEach
    void setUp() {
        idempotencyService = new IdempotencyService(redisTemplate, appProperties);
    }

    @Test
    @DisplayName("第一次看到 eventId 應該回傳 true")
    void firstTimeShouldAcquire() {
        when(redisTemplate.opsForValue()).thenReturn(ops);
        when(ops.setIfAbsent(eq("idem:event:e1"), eq("1"), any(Duration.class))).thenReturn(Boolean.TRUE);
        assertThat(idempotencyService.tryAcquire("e1")).isTrue();
    }

    @Test
    @DisplayName("重複的 eventId 應該回傳 false")
    void duplicateShouldNotAcquire() {
        when(redisTemplate.opsForValue()).thenReturn(ops);
        when(ops.setIfAbsent(anyString(), anyString(), any(Duration.class))).thenReturn(Boolean.FALSE);
        assertThat(idempotencyService.tryAcquire("e1")).isFalse();
    }

    @Test
    @DisplayName("空 eventId 必須丟出 IllegalArgumentException")
    void emptyEventIdShouldThrow() {
        assertThatThrownBy(() -> idempotencyService.tryAcquire(""))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    @DisplayName("release 會刪除對應 key")
    void releaseDeletesKey() {
        idempotencyService.release("e1");
        verify(redisTemplate).delete("idem:event:e1");
    }
}
