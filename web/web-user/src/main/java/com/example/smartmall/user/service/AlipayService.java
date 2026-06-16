package com.example.smartmall.user.service;

import com.example.smartmall.model.entity.PaymentRecord;

import java.util.Map;

/**
 * 支付宝支付服务
 */
public interface AlipayService {

    /**
     * 创建支付，返回支付宝支付页面 HTML 表单
     */
    String createPayment(Long orderId);

    /**
     * 处理支付宝异步回调通知
     */
    void handleNotify(Map<String, String> params);

    /**
     * 查询订单支付状态
     */
    PaymentRecord queryStatus(Long orderId);
}
