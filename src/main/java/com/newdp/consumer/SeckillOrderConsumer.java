package com.newdp.consumer;

import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import com.newdp.config.KafkaConfig;
import com.newdp.entity.VoucherOrder;
import com.newdp.service.IVoucherOrderService;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.redisson.api.RLock;
import org.redisson.api.RedissonClient;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.Acknowledgment;
import org.springframework.stereotype.Component;

import java.time.Duration;

/**
 * 秒杀订单消费者：手动提交 ACK、细粒度 Redisson 锁（userId:voucherId）、失败转入死信队列（DLT）。
 */
@Component
@Slf4j
public class SeckillOrderConsumer {

    @Resource
    private IVoucherOrderService voucherOrderService;

    @Resource
    private RedissonClient redissonClient;

    @Resource
    private KafkaTemplate<String, String> kafkaTemplate;

    @KafkaListener(topics = KafkaConfig.SECKILL_ORDER_TOPIC, groupId = "seckill-order-group")
    public void onMessage(String message, Acknowledgment ack) {
        VoucherOrder voucherOrder;
        try {
            voucherOrder = JSONUtil.toBean(message, VoucherOrder.class);
            if (voucherOrder == null || voucherOrder.getUserId() == null || voucherOrder.getVoucherId() == null) {
                throw new IllegalArgumentException("订单消息字段不完整");
            }
        } catch (Exception e) {
            log.error("订单消息反序列化失败，投递死信队列: payload={}", message, e);
            sendToDlt(message, e.getMessage());
            ack.acknowledge();
            return;
        }

        // 细粒度锁：仅对同一用户的同一张优惠券互斥，避免影响该用户同时抢购其他券
        String lockKey = "lock:order:" + voucherOrder.getUserId() + ":" + voucherOrder.getVoucherId();
        RLock lock = redissonClient.getLock(lockKey);
        boolean isLock = lock.tryLock();
        if (!isLock) {
            log.warn("订单正在并发处理中，稍后重新投递: lockKey={}", lockKey);
            ack.nack(Duration.ofSeconds(1));
            return;
        }
        try {
            voucherOrderService.createVoucherOrder(voucherOrder);
            log.info("订单创建完成: userId={}, voucherId={}, orderId={}",
                    voucherOrder.getUserId(), voucherOrder.getVoucherId(), voucherOrder.getId());
            ack.acknowledge();
        } catch (Exception e) {
            log.error("创建订单失败，投递死信队列: orderId={}, userId={}, voucherId={}",
                    voucherOrder.getId(), voucherOrder.getUserId(), voucherOrder.getVoucherId(), e);
            sendToDlt(message, e.getMessage());
            ack.acknowledge();
        } finally {
            if (lock.isHeldByCurrentThread()) {
                lock.unlock();
            }
        }
    }

    private void sendToDlt(String rawMessage, String reason) {
        JSONObject dltPayload = new JSONObject();
        dltPayload.set("rawMessage", rawMessage);
        dltPayload.set("reason", reason == null ? "unknown" : reason);
        dltPayload.set("failedAt", System.currentTimeMillis());
        kafkaTemplate.send(KafkaConfig.SECKILL_ORDER_DLT_TOPIC, dltPayload.toString())
                .whenComplete((res, ex) -> {
                    if (ex != null) {
                        log.error("订单死信投递失败，请人工介入: {}", dltPayload, ex);
                    }
                });
    }
}
