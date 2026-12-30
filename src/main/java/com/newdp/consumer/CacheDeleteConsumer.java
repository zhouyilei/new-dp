package com.newdp.consumer;

import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import com.newdp.config.KafkaConfig;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.Acknowledgment;
import org.springframework.stereotype.Component;

/**
 * 缓存删除失败补偿消费者：手动提交 ACK、有界退避重试（最多 5 次），超限后转入死信队列（DLT）并由 TTL 兜底。
 */
@Component
@Slf4j
public class CacheDeleteConsumer {

    public static final int MAX_RETRIES = 5;

    @Resource
    private StringRedisTemplate stringRedisTemplate;

    @Resource
    private KafkaTemplate<String, String> kafkaTemplate;

    @KafkaListener(topics = KafkaConfig.CACHE_DELETE_RETRY_TOPIC, groupId = "cache-delete-retry-group")
    public void onMessage(String message, Acknowledgment ack) {
        JSONObject payload;
        try {
            payload = JSONUtil.parseObj(message);
        } catch (Exception e) {
            log.error("无效缓存删除补偿消息，投递死信队列: {}", message, e);
            sendToDlt(message, e.getMessage());
            ack.acknowledge();
            return;
        }

        String key = payload.getStr("key");
        int retryCount = payload.getInt("retryCount", 0);
        if (key == null || key.isBlank()) {
            log.warn("缓存删除补偿消息缺少 key，跳过: {}", message);
            ack.acknowledge();
            return;
        }
        try {
            Boolean deleted = stringRedisTemplate.delete(key);
            log.info("缓存删除补偿执行成功: key={}, deleted={}, retryCount={}", key, deleted, retryCount);
            ack.acknowledge();
        } catch (Exception e) {
            if (retryCount < MAX_RETRIES) {
                int nextRetry = retryCount + 1;
                long backoffMs = Math.min(500L * nextRetry, 2000L);
                payload.set("retryCount", nextRetry);
                payload.set("timestamp", System.currentTimeMillis());
                log.warn("缓存删除补偿失败，退避 {}ms 后重新投递 ({}/{}): key={}",
                        backoffMs, nextRetry, MAX_RETRIES, key, e);
                try {
                    Thread.sleep(backoffMs);
                } catch (InterruptedException ie) {
                    Thread.currentThread().interrupt();
                }
                kafkaTemplate.send(KafkaConfig.CACHE_DELETE_RETRY_TOPIC, key, payload.toString());
            } else {
                log.error("缓存删除补偿达到最大重试次数 ({})，投递死信队列（将由物理 TTL 兜底过期）: key={}",
                        MAX_RETRIES, key, e);
                sendToDlt(payload.toString(), e.getMessage());
            }
            ack.acknowledge();
        }
    }

    private void sendToDlt(String rawMessage, String reason) {
        JSONObject dltPayload = new JSONObject();
        dltPayload.set("rawMessage", rawMessage);
        dltPayload.set("reason", reason == null ? "unknown" : reason);
        dltPayload.set("failedAt", System.currentTimeMillis());
        kafkaTemplate.send(KafkaConfig.CACHE_DELETE_RETRY_DLT_TOPIC, dltPayload.toString())
                .whenComplete((res, ex) -> {
                    if (ex != null) {
                        log.error("缓存删除死信投递失败，请人工介入: {}", dltPayload, ex);
                    }
                });
    }
}
