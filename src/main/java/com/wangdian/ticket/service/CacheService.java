package com.wangdian.ticket.service;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import java.time.Duration;
import java.util.function.Supplier;
/** Redis 缓存封装：开关关闭或 Redis 不可用时自动降级为直查，保证核心链路可用。 */
@Service
public class CacheService {
    private final StringRedisTemplate redis;
    private final boolean enabled;
    public CacheService(StringRedisTemplate redis, @Value("${app.features.redis-enabled:true}") boolean enabled) {
        this.redis = redis; this.enabled = enabled;
    }
    public String getOrLoad(String key, Duration ttl, Supplier<String> loader) {
        if (enabled) {
            try {
                String v = redis.opsForValue().get(key);
                if (v != null) return v;
                String loaded = loader.get();
                redis.opsForValue().set(key, loaded, ttl);
                return loaded;
            } catch (Exception ignored) { /* 降级 */ }
        }
        return loader.get();
    }
    public void evict(String key) {
        if (!enabled) return;
        try { redis.delete(key); } catch (Exception ignored) {}
    }
    /** 登录限流：窗口内计数，超限返回 false；Redis 不可用时放行（降级）。 */
    public boolean tryAcquire(String key, int limit, Duration window) {
        if (!enabled) return true;
        try {
            Long n = redis.opsForValue().increment(key);
            if (n != null && n == 1) redis.expire(key, window);
            return n == null || n <= limit;
        } catch (Exception e) { return true; }
    }
}
