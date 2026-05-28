package com.newdp.controller;


import com.newdp.dto.Result;
import com.newdp.limiter.annotation.RateLimiter;
import com.newdp.service.IVoucherOrderService;
import jakarta.annotation.Resource;
import org.springframework.web.bind.annotation.*;

/**
 * <p>
 * 前端控制器
 * </p>
 *
 * @author 虎哥
 * @since 2021-12-22
 */
@RestController
@RequestMapping("/voucher-order")
public class VoucherOrderController {

    @Resource
    private IVoucherOrderService voucherOrderService;

    @PostMapping("seckill/{id}")
    @RateLimiter(
            key = "seckill:stock:12",
            window = 10,
            limit = 5,
            message = "秒杀活动太火爆，请稍后再试",
            type = RateLimiter.LimitType.METHOD
    )
    public Result seckillVoucher(@PathVariable("id") Long voucherId) {
        return voucherOrderService.seckillVoucher(voucherId);
        //return Result.ok();   // 为了测试限流效果,就不执行内部逻辑了,如果没有被限流就直接返回成功
    }
}
