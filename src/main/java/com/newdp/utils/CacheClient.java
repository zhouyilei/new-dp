package com.newdp.utils;

import cn.hutool.core.lang.UUID;
import cn.hutool.core.util.BooleanUtil;
import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.io.ClassPathResource;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.Collections;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.function.Function;

@Component
@Slf4j
public class CacheClient {

    private static final long DEFAULT_LOGICAL_PHYSICAL_TTL_SECONDS = TimeUnit.HOURS.toSeconds(24);

    private static final DefaultRedisScript<Long> UNLOCK_SCRIPT;

    static {
        UNLOCK_SCRIPT = new DefaultRedisScript<>();
        UNLOCK_SCRIPT.setLocation(new ClassPathResource("unlock.lua"));
        UNLOCK_SCRIPT.setResultType(Long.class);
    }

    private static final ExecutorService CACHE_REBUILD_EXECUTOR = new ThreadPoolExecutor(
            4,
            10,
            60L,
            TimeUnit.SECONDS,
            new ArrayBlockingQueue<>(100),
            new ThreadPoolExecutor.CallerRunsPolicy()
    );

    private final StringRedisTemplate stringRedisTemplate;

    public CacheClient(StringRedisTemplate stringRedisTemplate) {
        this.stringRedisTemplate = stringRedisTemplate;
    }

    public void set(String key, Object value, Long time, TimeUnit unit) {
        stringRedisTemplate.opsForValue().set(key, JSONUtil.toJsonStr(value), time, unit);
    }

    /**
     * 逻辑过期写入，同时设置更长的物理 TTL 作为数据一致性兜底。
     */
    public void setWithLogicalExpire(String key, Object value, Long time, TimeUnit unit) {
        long physicalTtlSeconds = Math.max(unit.toSeconds(time) * 2, DEFAULT_LOGICAL_PHYSICAL_TTL_SECONDS);
        setWithLogicalExpire(key, value, time, unit, physicalTtlSeconds, TimeUnit.SECONDS);
    }

    public void setWithLogicalExpire(
            String key, Object value, Long time, TimeUnit unit, Long physicalTime, TimeUnit physicalUnit) {
        RedisData redisData = new RedisData();
        redisData.setData(value);
        redisData.setExpireTime(LocalDateTime.now().plusSeconds(unit.toSeconds(time)));
        stringRedisTemplate.opsForValue().set(key, JSONUtil.toJsonStr(redisData), physicalTime, physicalUnit);
    }

    /**
     * 空值缓存解决缓存穿透
     */
    public <R, ID> R queryWithPassThrough(
            String keyPrefix, ID id, Class<R> type, Function<ID, R> dbFallback, Long time, TimeUnit unit) {
        String key = keyPrefix + id;
        String json = stringRedisTemplate.opsForValue().get(key);
        if (StrUtil.isNotBlank(json)) {
            return JSONUtil.toBean(json, type);
        }
        if (json != null) {
            return null;
        }
        R r = dbFallback.apply(id);
        if (r == null) {
            stringRedisTemplate.opsForValue().set(key, "", RedisConstants.CACHE_NULL_TTL, TimeUnit.MINUTES);
            return null;
        }
        this.set(key, r, time, unit);
        return r;
    }

    /**
     * 互斥锁解决缓存击穿（基于 unlock.lua 安全释放）
     */
    public <R, ID> R queryWithMutex(
            String keyPrefix, ID id, Class<R> type, Function<ID, R> dbFallback, Long time, TimeUnit unit) {
        R r;
        String key = keyPrefix + id;
        String json = stringRedisTemplate.opsForValue().get(key);
        if (StrUtil.isNotBlank(json)) {
            return JSONUtil.toBean(json, type);
        }
        if (json != null) {
            return null;
        }
        String lockKey = RedisConstants.LOCK_SHOP_KEY + id;
        String lockToken = UUID.fastUUID().toString(true);
        boolean locked = false;
        try {
            locked = tryLock(lockKey, lockToken);
            if (!locked) {
                Thread.sleep(50);
                return queryWithMutex(keyPrefix, id, type, dbFallback, time, unit);
            }
            json = stringRedisTemplate.opsForValue().get(key);
            if (StrUtil.isNotBlank(json)) {
                return JSONUtil.toBean(json, type);
            }
            r = dbFallback.apply(id);
            if (r == null) {
                stringRedisTemplate.opsForValue().set(key, "", RedisConstants.CACHE_NULL_TTL, TimeUnit.MINUTES);
                return null;
            }
            this.set(key, r, time, unit);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new RuntimeException(e);
        } finally {
            if (locked) {
                unLock(lockKey, lockToken);
            }
        }
        return r;
    }

    /**
     * 逻辑过期 + 互斥锁（unlock.lua 校验持有者）+ double check 解决热点 Key 缓存击穿
     */
    public <R, ID> R queryWithLogicalExpire(
            String keyPrefix, ID id, Class<R> type, Function<ID, R> dbFallback, Long time, TimeUnit unit) {
        String key = keyPrefix + id;
        String json = stringRedisTemplate.opsForValue().get(key);
        if (StrUtil.isBlank(json)) {
            log.warn("缓存为空, key={}", key);
            return null;
        }
        RedisData redisData = JSONUtil.toBean(json, RedisData.class);
        R r = JSONUtil.toBean((JSONObject) redisData.getData(), type);
        LocalDateTime expireTime = redisData.getExpireTime();
        if (expireTime != null && expireTime.isAfter(LocalDateTime.now())) {
            return r;
        }

        String lockKey = RedisConstants.LOCK_SHOP_KEY + id;
        String lockToken = UUID.fastUUID().toString(true);
        boolean isLock = tryLock(lockKey, lockToken);
        if (isLock) {
            boolean submitted = false;
            try {
                // Double check：防止获取锁前已有其他线程完成重建
                String latestJson = stringRedisTemplate.opsForValue().get(key);
                if (StrUtil.isNotBlank(latestJson)) {
                    RedisData latestData = JSONUtil.toBean(latestJson, RedisData.class);
                    if (latestData.getExpireTime() != null && latestData.getExpireTime().isAfter(LocalDateTime.now())) {
                        return JSONUtil.toBean((JSONObject) latestData.getData(), type);
                    }
                }
                CACHE_REBUILD_EXECUTOR.submit(() -> {
                    try {
                        R fresh = dbFallback.apply(id);
                        if (fresh != null) {
                            this.setWithLogicalExpire(key, fresh, time, unit);
                        } else {
                            stringRedisTemplate.delete(key);
                        }
                    } catch (Exception e) {
                        log.error("异步重建缓存失败, key={}", key, e);
                    } finally {
                        unLock(lockKey, lockToken);
                    }
                });
                submitted = true;
            } finally {
                if (!submitted) {
                    unLock(lockKey, lockToken);
                }
            }
        }
        return r;
    }

    private boolean tryLock(String key, String lockToken) {
        Boolean flag = stringRedisTemplate.opsForValue()
                .setIfAbsent(key, lockToken, RedisConstants.LOCK_SHOP_TTL, TimeUnit.SECONDS);
        return BooleanUtil.isTrue(flag);
    }

    private void unLock(String key, String lockToken) {
        stringRedisTemplate.execute(UNLOCK_SCRIPT, Collections.singletonList(key), lockToken);
    }
}
