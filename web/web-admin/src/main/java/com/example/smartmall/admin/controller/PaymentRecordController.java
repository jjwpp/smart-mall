package com.example.smartmall.admin.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.smartmall.admin.service.PaymentRecordService;
import com.example.smartmall.common.result.Result;
import com.example.smartmall.model.entity.PaymentRecord;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.*;

/**
 * 管理员 - 支付记录控制器
 */
@Tag(name = "支付记录管理")
@RestController
@RequestMapping("/admin/payments")
public class PaymentRecordController {

    @Resource
    private PaymentRecordService paymentRecordService;

    @Operation(summary = "分页查询支付记录")
    @GetMapping
    public Result<Page<PaymentRecord>> page(
            @RequestParam(defaultValue = "1") Integer pageNum,
            @RequestParam(defaultValue = "10") Integer pageSize,
            @RequestParam(required = false) String paymentNo,
            @RequestParam(required = false) String channel) {
        LambdaQueryWrapper<PaymentRecord> wrapper = new LambdaQueryWrapper<>();
        wrapper.like(StringUtils.hasText(paymentNo), PaymentRecord::getPaymentNo, paymentNo)
                .eq(StringUtils.hasText(channel), PaymentRecord::getChannel, channel)
                .orderByDesc(PaymentRecord::getCreatedAt);
        return Result.ok(paymentRecordService.page(new Page<>(pageNum, pageSize), wrapper));
    }

    @Operation(summary = "查询支付记录详情")
    @GetMapping("/{id}")
    public Result<PaymentRecord> getById(@PathVariable Long id) {
        return Result.ok(paymentRecordService.getById(id));
    }

    @Operation(summary = "按订单ID查询支付记录")
    @GetMapping("/order/{orderId}")
    public Result<?> listByOrderId(@PathVariable Long orderId) {
        LambdaQueryWrapper<PaymentRecord> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(PaymentRecord::getOrderId, orderId)
                .orderByDesc(PaymentRecord::getCreatedAt);
        return Result.ok(paymentRecordService.list(wrapper));
    }
}
