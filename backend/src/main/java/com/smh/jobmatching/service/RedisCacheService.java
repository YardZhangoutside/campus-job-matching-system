package com.smh.jobmatching.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.redis.core.Cursor;
import org.springframework.data.redis.core.ScanOptions;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

/**
 * 基于 StringRedisTemplate 的 JSON 缓存工具，Redis异常时自动降级。
 */
@Service
public class RedisCacheService {

    private static final Logger log =
            LoggerFactory.getLogger(RedisCacheService.class);
    private static final String PREFIX = "campus-job:";

    private final StringRedisTemplate redisTemplate;
    private final ObjectMapper objectMapper;

    public RedisCacheService(
            StringRedisTemplate redisTemplate,
            ObjectMapper objectMapper
    ) {
        this.redisTemplate = redisTemplate;
        this.objectMapper = objectMapper;
    }

    public <T> T get(String key, Class<T> type) {
        try {
            String json = redisTemplate.opsForValue().get(fullKey(key));
            return json == null ? null : objectMapper.readValue(json, type);
        } catch (Exception exception) {
            log.warn("Redis cache read failed for key {}: {}", key, exception.getMessage());
            return null;
        }
    }

    public <T> T get(String key, TypeReference<T> typeReference) {
        try {
            String json = redisTemplate.opsForValue().get(fullKey(key));
            return json == null ? null : objectMapper.readValue(json, typeReference);
        } catch (Exception exception) {
            log.warn("Redis cache read failed for key {}: {}", key, exception.getMessage());
            return null;
        }
    }

    public void set(String key, Object value, Duration ttl) {
        try {
            String json = objectMapper.writeValueAsString(value);
            redisTemplate.opsForValue().set(fullKey(key), json, ttl);
        } catch (Exception exception) {
            log.warn("Redis cache write failed for key {}: {}", key, exception.getMessage());
        }
    }

    public void delete(String key) {
        try {
            redisTemplate.delete(fullKey(key));
        } catch (Exception exception) {
            log.warn("Redis cache delete failed for key {}: {}", key, exception.getMessage());
        }
    }

    public void deleteByPattern(String pattern) {
        try {
            List<String> keys = new ArrayList<>();
            ScanOptions options = ScanOptions.scanOptions()
                    .match(fullKey(pattern))
                    .count(200)
                    .build();
            try (Cursor<String> cursor = redisTemplate.scan(options)) {
                while (cursor.hasNext()) {
                    keys.add(cursor.next());
                }
            }
            if (!keys.isEmpty()) {
                redisTemplate.delete(keys);
            }
        } catch (Exception exception) {
            log.warn("Redis cache scan failed for pattern {}: {}", pattern, exception.getMessage());
        }
    }

    private String fullKey(String key) {
        return PREFIX + key;
    }
}
