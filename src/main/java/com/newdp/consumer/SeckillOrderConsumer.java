package com.newdp.consumer;

import cn.hutool.json.JSONUtil;
import com.newdp.entity.VoucherOrder;
import com.newdp.service.IVoucherOrderService;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.redisson.api.RLock;
import org.redisson.api.RedissonClient;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
@Slf4j
public class SeckillOrderConsumer {

    @PostConstruct
    public void init() {
        log.warn("=== SeckillOrderConsumer Bean 已创建 ===");
    }

    @Resource
    private IVoucherOrderService voucherOrderService;

    @Resource
    private RedissonClient redissonClient;

    @KafkaListener(topics = "seckill-order", groupId = "seckill-order-group")
    public void onMessage(String message) {
        VoucherOrder voucherOrder = JSONUtil.toBean(message, VoucherOrder.class);
        Long userId = voucherOrder.getUserId();
        RLock lock = redissonClient.getLock("lock:order:" + userId);
        boolean isLock = lock.tryLock();
        if (!isLock) {
            log.error("不允许重复下单");
            return;
        }
        try {
            voucherOrderService.createVoucherOrder(voucherOrder);
            log.info("订单创建成功: userId={}, voucherId={}, orderId={}",
                    voucherOrder.getUserId(), voucherOrder.getVoucherId(), voucherOrder.getId());
        } catch (Exception e) {
            log.error("创建订单失败", e);
        } finally {
            lock.unlock();
        }
    }
}
