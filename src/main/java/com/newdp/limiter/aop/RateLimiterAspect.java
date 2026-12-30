package com.newdp.limiter.aop;

import cn.hutool.core.lang.UUID;
import com.newdp.dto.UserDTO;
import com.newdp.limiter.annotation.RateLimiter;
import com.newdp.limiter.exception.RateLimitException;
import com.newdp.utils.UserHolder;
import jakarta.annotation.Resource;
import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.JoinPoint;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.annotation.Before;
import org.aspectj.lang.reflect.MethodSignature;
import org.springframework.core.io.ClassPathResource;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestAttributes;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.lang.reflect.Method;
import java.util.Collections;

@Slf4j
@Aspect
@Component
public class RateLimiterAspect {

    @Resource
    private StringRedisTemplate stringRedisTemplate;

    private static final DefaultRedisScript<Long> SLIDING_WINDOW_SCRIPT;

    static {
        SLIDING_WINDOW_SCRIPT = new DefaultRedisScript<>();
        SLIDING_WINDOW_SCRIPT.setLocation(new ClassPathResource("limiter.lua"));
        SLIDING_WINDOW_SCRIPT.setResultType(Long.class);
    }

    @Before("@annotation(rateLimiter)")
    public void doBefore(JoinPoint point, RateLimiter rateLimiter) {
        String fullKey = buildRateLimitKey(point, rateLimiter, rateLimiter.key());
        Long result = executeSlidingWindowScript(fullKey, (long) rateLimiter.window(), (long) rateLimiter.limit());
        if (result != null && result == 0) {
            log.warn("触发滑动窗口限流: key={}, type={}, window={}s, limit={}",
                    fullKey, rateLimiter.type(), rateLimiter.window(), rateLimiter.limit());
            throw new RateLimitException(rateLimiter.message());
        }
    }

    public Long executeSlidingWindowScript(String key, Long window, Long limit) {
        long now = System.currentTimeMillis();
        String memberId = now + "-" + UUID.fastUUID().toString(true);
        log.debug("执行限流校验: key={}, window={}s, limit={}", key, window, limit);
        return stringRedisTemplate.execute(
                SLIDING_WINDOW_SCRIPT,
                Collections.singletonList(key),
                window.toString(), limit.toString(), Long.toString(now), memberId
        );
    }

    private String buildRateLimitKey(JoinPoint point, RateLimiter rateLimiter, String baseKey) {
        StringBuilder keyBuilder = new StringBuilder(baseKey);
        MethodSignature signature = (MethodSignature) point.getSignature();
        Method method = signature.getMethod();

        keyBuilder.append(method.getDeclaringClass().getName())
                .append(":")
                .append(method.getName());

        switch (rateLimiter.type()) {
            case IP:
                keyBuilder.append(":ip:").append(getClientIp());
                break;
            case USER:
                keyBuilder.append(":user:").append(getCurrentUserId());
                break;
            case METHOD:
            default:
                break;
        }
        return keyBuilder.toString();
    }

    private String getClientIp() {
        RequestAttributes attrs = RequestContextHolder.getRequestAttributes();
        if (!(attrs instanceof ServletRequestAttributes servletAttrs)) {
            return "unknown";
        }
        HttpServletRequest request = servletAttrs.getRequest();
        String ip = request.getHeader("X-Forwarded-For");
        if (ip == null || ip.isEmpty() || "unknown".equalsIgnoreCase(ip)) {
            ip = request.getHeader("Proxy-Client-IP");
        }
        if (ip == null || ip.isEmpty() || "unknown".equalsIgnoreCase(ip)) {
            ip = request.getHeader("WL-Proxy-Client-IP");
        }
        if (ip == null || ip.isEmpty() || "unknown".equalsIgnoreCase(ip)) {
            ip = request.getRemoteAddr();
        }
        if (ip != null && ip.contains(",")) {
            ip = ip.split(",")[0].trim();
        }
        return ip == null ? "unknown" : ip;
    }

    private String getCurrentUserId() {
        UserDTO user = UserHolder.getUser();
        if (user != null && user.getId() != null) {
            return String.valueOf(user.getId());
        }
        return "anonymous:" + getClientIp();
    }
}
