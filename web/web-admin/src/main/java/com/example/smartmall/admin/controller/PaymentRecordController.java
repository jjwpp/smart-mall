package com.example.smartmall.admin.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.smartmall.common.api.ApiResponse;
import com.example.smartmall.model.entity.PaymentRecord;
import com.example.smartmall.admin.service.PaymentRecordService;
import org.springframework.web.bind.annotation.*;

/**
 * 管理员 - 支付记录控制器
 */
@RestController
@RequestMapping("/admin/payments")
public class PaymentRecordController {

    private final PaymentRecordService paymentRecordService;

    public PaymentRecordController(PaymentRecordService paymentRecordService) {
        this.paymentRecordService = paymentRecordService;
    }

    /** 分页查询支付记录 */
    @GetMapping
    public ApiResponse<Page<PaymentRecord>> list(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) Long orderId) {
        LambdaQueryWrapper<PaymentRecord> wrapper = new LambdaQueryWrapper<>();
        if (status != null && !status.isBlank()) {
            wrapper.eq(PaymentRecord::getStatus, status);
        }
        if (orderId != null) {
            wrapper.eq(PaymentRecord::getOrderId, orderId);
        }
        wrapper.orderByDesc(PaymentRecord::getCreatedAt);
        return ApiResponse.ok(paymentRecordService.page(new Page<>(page, size), wrapper));
    }

    /** 根据ID查询支付记录 */
    @GetMapping("/{id}")
    public ApiResponse<PaymentRecord> getById(@PathVariable Long id) {
        return ApiResponse.ok(paymentRecordService.getById(id));
    }
}
