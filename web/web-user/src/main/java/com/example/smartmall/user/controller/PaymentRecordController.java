package com.example.smartmall.user.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.smartmall.common.api.ApiResponse;
import com.example.smartmall.model.entity.PaymentRecord;
import com.example.smartmall.user.service.PaymentRecordService;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 用户 - 支付记录控制器
 */
@RestController
@RequestMapping("/user/payments")
public class PaymentRecordController {

    private final PaymentRecordService paymentRecordService;

    public PaymentRecordController(PaymentRecordService paymentRecordService) {
        this.paymentRecordService = paymentRecordService;
    }

    /** 查询订单的支付记录 */
    @GetMapping
    public ApiResponse<List<PaymentRecord>> list(@RequestParam Long orderId) {
        LambdaQueryWrapper<PaymentRecord> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(PaymentRecord::getOrderId, orderId)
               .orderByDesc(PaymentRecord::getCreatedAt);
        return ApiResponse.ok(paymentRecordService.list(wrapper));
    }

    /** 根据ID查询支付记录 */
    @GetMapping("/{id}")
    public ApiResponse<PaymentRecord> getById(@PathVariable Long id) {
        return ApiResponse.ok(paymentRecordService.getById(id));
    }
}
