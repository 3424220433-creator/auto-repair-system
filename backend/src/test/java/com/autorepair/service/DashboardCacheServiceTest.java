package com.autorepair.service;

import com.autorepair.vo.DashboardSummaryResponse;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.junit.jupiter.api.Test;
import org.springframework.data.redis.RedisConnectionFailureException;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class DashboardCacheServiceTest {

    @Test
    @SuppressWarnings("unchecked")
    void cachesSummaryAndEvictsOnWrite() {
        StringRedisTemplate redisTemplate = mock(StringRedisTemplate.class);
        ValueOperations<String, String> valueOps = mock(ValueOperations.class);
        when(redisTemplate.opsForValue()).thenReturn(valueOps);
        ObjectMapper mapper = new ObjectMapper().registerModule(new JavaTimeModule());

        DashboardCacheService service = new DashboardCacheService(redisTemplate, mapper, true, 30);
        DashboardSummaryResponse summary = new DashboardSummaryResponse(
                Map.of("REPAIRING", 1L), 2L, 10000L, 0, List.of(), List.of(), LocalDateTime.now());

        service.put(summary);
        verify(valueOps).set(anyString(), anyString(), any(Duration.class));

        service.evict();
        verify(redisTemplate, times(1)).delete("dashboard:summary");
    }

    @Test
    void degradesCleanlyWhenRedisEvictFails() {
        StringRedisTemplate redisTemplate = mock(StringRedisTemplate.class);
        doThrow(new RedisConnectionFailureException("connection refused"))
                .when(redisTemplate).delete("dashboard:summary");
        ObjectMapper mapper = new ObjectMapper().registerModule(new JavaTimeModule());

        DashboardCacheService service = new DashboardCacheService(redisTemplate, mapper, true, 30);
        service.evict();
        service.evict();

        assertThat(service.get()).isNull();
        verify(redisTemplate, times(1)).delete("dashboard:summary");
    }
}
