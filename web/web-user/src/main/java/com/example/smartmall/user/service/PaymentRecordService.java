package com.example.smartmall.user.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.example.smartmall.model.entity.PaymentRecord;

public interface PaymentRecordService extends IService<PaymentRecord> {

    /**
     * 执行付款：更新支付记录和订单状态，扣减库存
     *
     * @param paymentRecordId 支付记录ID
     * @return 更新后的支付记录
     */
    PaymentRecord pay(Long paymentRecordId);

    /**
     * 按订单ID付款：自动查找或创建支付记录后执行付款
     *
     * @param orderId 订单ID
     * @return 支付记录
     */
    PaymentRecord payByOrderId(Long orderId);
}
