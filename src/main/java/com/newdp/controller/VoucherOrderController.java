package com.newdp.controller;

import com.newdp.dto.Result;
import com.newdp.limiter.annotation.RateLimiter;
import com.newdp.service.IVoucherOrderService;
import jakarta.annotation.Resource;
import org.springframework.web.bind.annotation.*;

/**
 * 优惠券订单控制器：支持秒杀下单（全局限流）、订单支付（用户维度限流）、订单取消与查询。
 */
@RestController
@RequestMapping("/voucher-order")
public class VoucherOrderController {

    @Resource
    private IVoucherOrderService voucherOrderService;

    @PostMapping("/seckill/{id}")
    @RateLimiter(
            key = "rate_limit:seckill:",
            window = 10,
            limit = 5,
            message = "秒杀活动太火爆，请稍后再试",
            type = RateLimiter.LimitType.METHOD
    )
    public Result seckillVoucher(@PathVariable("id") Long voucherId) {
        return voucherOrderService.seckillVoucher(voucherId);
    }

    @PostMapping("/{id}/pay")
    @RateLimiter(
            key = "rate_limit:pay:",
            window = 10,
            limit = 5,
            message = "支付请求过于频繁，请稍后再试",
            type = RateLimiter.LimitType.USER
    )
    public Result payOrder(
            @PathVariable("id") Long orderId,
            @RequestParam(value = "payType", defaultValue = "1") Integer payType
    ) {
        return voucherOrderService.payOrder(orderId, payType);
    }

    @PostMapping("/{id}/cancel")
    public Result cancelOrder(@PathVariable("id") Long orderId) {
        return voucherOrderService.cancelOrder(orderId);
    }

    @GetMapping("/mine")
    public Result queryMyOrders() {
        return voucherOrderService.queryMyOrders();
    }
}
