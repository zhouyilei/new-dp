package com.newdp.service.impl;

import cn.hutool.json.JSONUtil;

import com.newdp.dto.Result;
import com.newdp.entity.SeckillVoucher;
import com.newdp.entity.VoucherOrder;
import com.newdp.mapper.VoucherOrderMapper;
import com.newdp.service.ISeckillVoucherService;
import com.newdp.service.IVoucherOrderService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.newdp.utils.RedisIdWorker;
import com.newdp.utils.UserHolder;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.io.ClassPathResource;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collections;
import java.util.List;
import java.util.Set;

/**
 * <p>
 * 服务实现类
 * </p>
 *
 * @author 虎哥
 * @since 2021-12-22
 */
@Service
@Slf4j
public class VoucherOrderServiceImpl extends ServiceImpl<VoucherOrderMapper, VoucherOrder> implements IVoucherOrderService {

    @Resource
    private ISeckillVoucherService seckillVoucherService;

    @Resource
    private RedisIdWorker redisIdWorker;

    @Resource
    private StringRedisTemplate stringRedisTemplate;

    @Resource
    private KafkaTemplate<String, String> kafkaTemplate;

    public static final DefaultRedisScript<Long> SECKILL_SCRIPT;

    static {
        SECKILL_SCRIPT = new DefaultRedisScript<>();
        SECKILL_SCRIPT.setLocation(new ClassPathResource("seckill.lua"));
        SECKILL_SCRIPT.setResultType(Long.class);
    }

    @Override
    public Result seckillVoucher(Long voucherId) {
        Long userId = UserHolder.getUser().getId();
        long orderId = redisIdWorker.nextId("order");
        Long result = stringRedisTemplate.execute(
                SECKILL_SCRIPT,
                Collections.emptyList(),
                voucherId.toString(),
                userId.toString(),
                String.valueOf(orderId)
        );

        int r = result.intValue();
        if (r != 0) {
            return Result.fail(r == 1 ? "库存不足" : "不能重复下单");
        }

        VoucherOrder voucherOrder = new VoucherOrder();
        voucherOrder.setId(orderId);
        voucherOrder.setUserId(userId);
        voucherOrder.setVoucherId(voucherId);
        voucherOrder.setCreateTime(java.time.LocalDateTime.now());
        voucherOrder.setUpdateTime(java.time.LocalDateTime.now());
        kafkaTemplate.send("seckill-order", String.valueOf(orderId), JSONUtil.toJsonStr(voucherOrder))
                .whenComplete((sendResult, ex) -> {
                    if (ex == null) {
                        log.info("Kafka 发送成功: orderId={}, offset={}",
                                orderId, sendResult.getRecordMetadata().offset());
                    } else {
                        log.error("Kafka 发送失败: orderId={}", orderId, ex);
                    }
                });

        return Result.ok(orderId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void createVoucherOrder(VoucherOrder voucherOrder) {
        if (voucherOrder.getCreateTime() == null) {
            voucherOrder.setCreateTime(java.time.LocalDateTime.now());
        }
        if (voucherOrder.getUpdateTime() == null) {
            voucherOrder.setUpdateTime(java.time.LocalDateTime.now());
        }
        Long userId = voucherOrder.getUserId();
        Long count = query()
                .eq("user_id", userId)
                .eq("voucher_id", voucherOrder.getVoucherId())
                .count();
        if (count > 0) {
            log.warn("用户已购买，跳过: userId={}, voucherId={}", userId, voucherOrder.getVoucherId());
            return;
        }

        boolean success = seckillVoucherService.update()
                .setSql("stock = stock - 1")
                .eq("voucher_id", voucherOrder.getVoucherId()).gt("stock", 0)
                .update();
        if (!success) {
            throw new RuntimeException("DB库存扣减失败: voucherId=" + voucherOrder.getVoucherId());
        }
        save(voucherOrder);
    }

    @Scheduled(fixedDelay = 60000)
    public void reconcileOrders() {
        List<SeckillVoucher> seckillVouchers = seckillVoucherService.list();
        for (SeckillVoucher sv : seckillVouchers) {
            String orderKey = "seckill:order:" + sv.getVoucherId();
            Set<String> userIds = stringRedisTemplate.opsForSet().members(orderKey);
            if (userIds == null || userIds.isEmpty()) {
                continue;
            }
            for (String userIdStr : userIds) {
                Long userId = Long.valueOf(userIdStr);
                Long count = query()
                        .eq("user_id", userId)
                        .eq("voucher_id", sv.getVoucherId())
                        .count();
                if (count == 0) {
                    log.warn("对账发现缺失订单，补发 Kafka: voucherId={}, userId={}",
                            sv.getVoucherId(), userId);
                    long orderId = redisIdWorker.nextId("order");
                    VoucherOrder vo = new VoucherOrder();
                    vo.setId(orderId);
                    vo.setUserId(userId);
                    vo.setVoucherId(sv.getVoucherId());
                    vo.setCreateTime(java.time.LocalDateTime.now());
                    vo.setUpdateTime(java.time.LocalDateTime.now());
                    kafkaTemplate.send("seckill-order", String.valueOf(orderId),
                            JSONUtil.toJsonStr(vo))
                            .whenComplete((sendResult, ex) -> {
                                if (ex == null) {
                                    log.info("对账补发 Kafka 成功: orderId={}, offset={}",
                                            orderId, sendResult.getRecordMetadata().offset());
                                } else {
                                    log.error("对账补发 Kafka 失败: orderId={}", orderId, ex);
                                }
                            });
                }
            }
        }
    }
}
