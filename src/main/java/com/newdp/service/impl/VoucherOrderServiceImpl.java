package com.newdp.service.impl;

import cn.hutool.json.JSONUtil;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.newdp.config.KafkaConfig;
import com.newdp.dto.Result;
import com.newdp.entity.SeckillVoucher;
import com.newdp.entity.VoucherOrder;
import com.newdp.mapper.VoucherOrderMapper;
import com.newdp.service.ISeckillVoucherService;
import com.newdp.service.IVoucherOrderService;
import com.newdp.utils.RedisConstants;
import com.newdp.utils.RedisIdWorker;
import com.newdp.utils.UserHolder;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.redisson.api.RLock;
import org.redisson.api.RedissonClient;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ClassPathResource;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.concurrent.TimeUnit;

/**
 * 秒杀订单服务实现：时间窗校验、Redis+Lua 原子校验、Kafka 异步下单、
 * 分布式锁保护的超时关单与对账补发、乐观锁防并发冲突。
 */
@Service
@Slf4j
public class VoucherOrderServiceImpl extends ServiceImpl<VoucherOrderMapper, VoucherOrder> implements IVoucherOrderService {

    public static final int ORDER_STATUS_UNPAID = 1;
    public static final int ORDER_STATUS_PAID = 2;
    public static final int ORDER_STATUS_CANCELLED = 4;

    private static final String INFLIGHT_KEY_PREFIX = "seckill:inflight:";
    private static final String TASK_LOCK_CLOSE_ORDERS = "lock:task:close_expired_orders";
    private static final String TASK_LOCK_RECONCILE = "lock:task:reconcile_orders";

    @Value("${newdp.order.unpaid-timeout-minutes:15}")
    private long unpaidTimeoutMinutes;

    @Resource
    private ISeckillVoucherService seckillVoucherService;

    @Resource
    private RedisIdWorker redisIdWorker;

    @Resource
    private StringRedisTemplate stringRedisTemplate;

    @Resource
    private KafkaTemplate<String, String> kafkaTemplate;

    @Resource
    private TransactionTemplate transactionTemplate;

    @Resource
    private RedissonClient redissonClient;

    public static final DefaultRedisScript<Long> SECKILL_SCRIPT;

    static {
        SECKILL_SCRIPT = new DefaultRedisScript<>();
        SECKILL_SCRIPT.setLocation(new ClassPathResource("seckill.lua"));
        SECKILL_SCRIPT.setResultType(Long.class);
    }

    @Override
    public Result seckillVoucher(Long voucherId) {
        // 1. 服务端校验秒杀券是否存在及活动时间窗口（防止绕过前端提前/过期下单）
        SeckillVoucher sv = seckillVoucherService.getById(voucherId);
        if (sv == null) {
            return Result.fail("秒杀券不存在");
        }
        LocalDateTime now = LocalDateTime.now();
        if (sv.getBeginTime() != null && now.isBefore(sv.getBeginTime())) {
            return Result.fail("秒杀尚未开始");
        }
        if (sv.getEndTime() != null && now.isAfter(sv.getEndTime())) {
            return Result.fail("秒杀已结束");
        }

        // 2. Redis + Lua 原子校验库存与一人一单
        Long userId = UserHolder.getUser().getId();
        long orderId = redisIdWorker.nextId("order");
        Long result = stringRedisTemplate.execute(
                SECKILL_SCRIPT,
                Collections.emptyList(),
                voucherId.toString(),
                userId.toString(),
                String.valueOf(orderId)
        );

        int r = result == null ? 1 : result.intValue();
        if (r != 0) {
            return Result.fail(r == 1 ? "库存不足" : "不能重复下单");
        }

        // 3. 标记短期在途状态（60s），避免刚投递 Kafka 时被对账任务误判为缺失订单重复补发
        stringRedisTemplate.opsForValue().set(inflightKey(voucherId, userId), "1", 60, TimeUnit.SECONDS);

        VoucherOrder voucherOrder = new VoucherOrder();
        voucherOrder.setId(orderId);
        voucherOrder.setUserId(userId);
        voucherOrder.setVoucherId(voucherId);
        voucherOrder.setStatus(ORDER_STATUS_UNPAID);
        voucherOrder.setCreateTime(now);
        voucherOrder.setUpdateTime(now);
        kafkaTemplate.send(KafkaConfig.SECKILL_ORDER_TOPIC, String.valueOf(orderId), JSONUtil.toJsonStr(voucherOrder))
                .whenComplete((sendResult, ex) -> {
                    if (ex == null) {
                        log.info("Kafka 发送成功: orderId={}, offset={}",
                                orderId, sendResult.getRecordMetadata().offset());
                    } else {
                        // 发送失败时立即移除在途标记，便于对账任务下次扫描尽快补发
                        stringRedisTemplate.delete(inflightKey(voucherId, userId));
                        log.error("Kafka 发送失败，已清除在途标记等待对账补发: orderId={}", orderId, ex);
                    }
                });

        // 以字符串返回 64 位订单号，避免前端 JS Number 精度丢失
        return Result.ok(String.valueOf(orderId));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void createVoucherOrder(VoucherOrder voucherOrder) {
        LocalDateTime now = LocalDateTime.now();
        if (voucherOrder.getCreateTime() == null) {
            voucherOrder.setCreateTime(now);
        }
        if (voucherOrder.getUpdateTime() == null) {
            voucherOrder.setUpdateTime(now);
        }
        if (voucherOrder.getStatus() == null) {
            voucherOrder.setStatus(ORDER_STATUS_UNPAID);
        }
        Long userId = voucherOrder.getUserId();
        Long voucherId = voucherOrder.getVoucherId();
        Long count = query()
                .eq("user_id", userId)
                .eq("voucher_id", voucherId)
                .ne("status", ORDER_STATUS_CANCELLED)
                .count();
        if (count > 0) {
            stringRedisTemplate.delete(inflightKey(voucherId, userId));
            log.warn("用户已购买，跳过: userId={}, voucherId={}", userId, voucherId);
            return;
        }

        // 乐观锁扣减库存（stock > 0）
        boolean success = seckillVoucherService.update()
                .setSql("stock = stock - 1")
                .eq("voucher_id", voucherId)
                .gt("stock", 0)
                .update();
        if (!success) {
            throw new RuntimeException("DB库存扣减失败: voucherId=" + voucherId);
        }
        save(voucherOrder);
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    stringRedisTemplate.delete(inflightKey(voucherId, userId));
                }
            });
        } else {
            stringRedisTemplate.delete(inflightKey(voucherId, userId));
        }
    }

    @Override
    public Result payOrder(Long orderId, Integer payType) {
        Long userId = UserHolder.getUser().getId();
        int finalPayType = (payType != null && payType >= 1 && payType <= 3) ? payType : 1;
        LocalDateTime now = LocalDateTime.now();

        // 乐观锁：仅当订单处于未支付(status=1)状态时才允许完成支付，防止与超时关单并发冲突
        boolean paid = update()
                .set("status", ORDER_STATUS_PAID)
                .set("pay_type", finalPayType)
                .set("pay_time", now)
                .set("update_time", now)
                .eq("id", orderId)
                .eq("user_id", userId)
                .eq("status", ORDER_STATUS_UNPAID)
                .update();

        if (!paid) {
            VoucherOrder current = getById(orderId);
            if (current == null || !userId.equals(current.getUserId())) {
                return Result.fail("订单不存在");
            }
            if (current.getStatus() == ORDER_STATUS_PAID) {
                return Result.fail("订单已支付，请勿重复支付");
            }
            if (current.getStatus() == ORDER_STATUS_CANCELLED) {
                return Result.fail("订单已取消或超时关闭，无法支付");
            }
            return Result.fail("当前订单状态不允许支付");
        }
        return Result.ok();
    }

    @Override
    public Result cancelOrder(Long orderId) {
        Long userId = UserHolder.getUser().getId();
        VoucherOrder current = getById(orderId);
        if (current == null || !userId.equals(current.getUserId())) {
            return Result.fail("订单不存在");
        }
        boolean closed = closeOrder(orderId);
        if (!closed) {
            VoucherOrder latest = getById(orderId);
            if (latest != null && latest.getStatus() == ORDER_STATUS_PAID) {
                return Result.fail("订单已支付，无法取消");
            }
            return Result.fail("订单已取消或状态已变更");
        }
        return Result.ok();
    }

    @Override
    public boolean closeOrder(Long orderId) {
        Boolean closed = transactionTemplate.execute(txStatus -> {
            VoucherOrder order = getById(orderId);
            if (order == null || order.getStatus() != ORDER_STATUS_UNPAID) {
                return false;
            }
            // 乐观锁：仅当订单仍为未支付(status=1)时才允许关闭，与支付操作互斥
            boolean updated = update()
                    .set("status", ORDER_STATUS_CANCELLED)
                    .set("update_time", LocalDateTime.now())
                    .eq("id", orderId)
                    .eq("status", ORDER_STATUS_UNPAID)
                    .update();
            if (!updated) {
                return false;
            }

            // 恢复 DB 库存
            seckillVoucherService.update()
                    .setSql("stock = stock + 1")
                    .eq("voucher_id", order.getVoucherId())
                    .update();

            // 事务提交后再幂等回滚 Redis 订单集合与库存，避免回滚脏写
            Long voucherId = order.getVoucherId();
            Long userId = order.getUserId();
            if (TransactionSynchronizationManager.isSynchronizationActive()) {
                TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                    @Override
                    public void afterCommit() {
                        restoreRedisStockIdempotently(voucherId, userId);
                    }
                });
            } else {
                restoreRedisStockIdempotently(voucherId, userId);
            }
            return true;
        });
        return Boolean.TRUE.equals(closed);
    }

    private void restoreRedisStockIdempotently(Long voucherId, Long userId) {
        String orderKey = "seckill:order:" + voucherId;
        String stockKey = RedisConstants.SECKILL_STOCK_KEY + voucherId;
        Long removed = stringRedisTemplate.opsForSet().remove(orderKey, String.valueOf(userId));
        if (removed != null && removed > 0) {
            stringRedisTemplate.opsForValue().increment(stockKey);
            stringRedisTemplate.delete(inflightKey(voucherId, userId));
            log.info("关单回滚 Redis 库存完成: voucherId={}, userId={}", voucherId, userId);
        }
    }

    @Override
    public Result queryMyOrders() {
        Long userId = UserHolder.getUser().getId();
        List<VoucherOrder> orders = query()
                .eq("user_id", userId)
                .orderByDesc("create_time")
                .list();
        return Result.ok(orders);
    }

    /**
     * Spring Task 定时任务：分布式锁保护，扫描并自动关闭超时未支付订单。
     */
    @Scheduled(fixedDelay = 60000)
    public void closeExpiredUnpaidOrders() {
        RLock taskLock = redissonClient.getLock(TASK_LOCK_CLOSE_ORDERS);
        if (!taskLock.tryLock()) {
            return;
        }
        try {
            LocalDateTime deadline = LocalDateTime.now().minusMinutes(unpaidTimeoutMinutes);
            List<VoucherOrder> expiredOrders = query()
                    .eq("status", ORDER_STATUS_UNPAID)
                    .le("create_time", deadline)
                    .list();
            if (expiredOrders.isEmpty()) {
                return;
            }
            int closedCount = 0;
            for (VoucherOrder order : expiredOrders) {
                try {
                    if (closeOrder(order.getId())) {
                        closedCount++;
                        log.info("超时未支付订单已自动关闭: orderId={}, voucherId={}, userId={}",
                                order.getId(), order.getVoucherId(), order.getUserId());
                    }
                } catch (Exception e) {
                    log.error("自动关闭超时订单失败: orderId={}", order.getId(), e);
                }
            }
            if (closedCount > 0) {
                log.info("本次定时关单完成，共关闭 {} 笔超时订单", closedCount);
            }
        } finally {
            if (taskLock.isHeldByCurrentThread()) {
                taskLock.unlock();
            }
        }
    }

    /**
     * Spring Task 定时对账任务：分布式锁保护，跳过在途订单，比对 Redis 订单集合与 MySQL 并补发缺失订单。
     */
    @Scheduled(fixedDelay = 60000)
    public void reconcileOrders() {
        RLock taskLock = redissonClient.getLock(TASK_LOCK_RECONCILE);
        if (!taskLock.tryLock()) {
            return;
        }
        try {
            List<SeckillVoucher> seckillVouchers = seckillVoucherService.list();
            for (SeckillVoucher sv : seckillVouchers) {
                String orderKey = "seckill:order:" + sv.getVoucherId();
                Set<String> userIds = stringRedisTemplate.opsForSet().members(orderKey);
                if (userIds == null || userIds.isEmpty()) {
                    continue;
                }
                for (String userIdStr : userIds) {
                    Long userId = Long.valueOf(userIdStr);
                    // 跳过仍在 Kafka 在途窗口内（60s）的下单请求，避免误判重复补发
                    if (Boolean.TRUE.equals(stringRedisTemplate.hasKey(inflightKey(sv.getVoucherId(), userId)))) {
                        continue;
                    }
                    Long count = query()
                            .eq("user_id", userId)
                            .eq("voucher_id", sv.getVoucherId())
                            .ne("status", ORDER_STATUS_CANCELLED)
                            .count();
                    if (count == 0) {
                        log.warn("对账发现缺失订单，补发 Kafka: voucherId={}, userId={}",
                                sv.getVoucherId(), userId);
                        long orderId = redisIdWorker.nextId("order");
                        LocalDateTime now = LocalDateTime.now();
                        VoucherOrder vo = new VoucherOrder();
                        vo.setId(orderId);
                        vo.setUserId(userId);
                        vo.setVoucherId(sv.getVoucherId());
                        vo.setStatus(ORDER_STATUS_UNPAID);
                        vo.setCreateTime(now);
                        vo.setUpdateTime(now);
                        kafkaTemplate.send(KafkaConfig.SECKILL_ORDER_TOPIC, String.valueOf(orderId), JSONUtil.toJsonStr(vo))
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
        } finally {
            if (taskLock.isHeldByCurrentThread()) {
                taskLock.unlock();
            }
        }
    }

    private String inflightKey(Long voucherId, Long userId) {
        return INFLIGHT_KEY_PREFIX + voucherId + ":" + userId;
    }
}
