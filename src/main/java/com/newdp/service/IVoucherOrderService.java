package com.newdp.service;

import com.newdp.dto.Result;
import com.newdp.entity.VoucherOrder;
import com.baomidou.mybatisplus.extension.service.IService;

/**
 * <p>
 * 服务类
 * </p>
 *
 */
public interface IVoucherOrderService extends IService<VoucherOrder> {

    Result seckillVoucher(Long voucherId);

    void createVoucherOrder(VoucherOrder voucherOrder);

    Result payOrder(Long orderId, Integer payType);

    Result cancelOrder(Long orderId);

    boolean closeOrder(Long orderId);

    Result queryMyOrders();
}
