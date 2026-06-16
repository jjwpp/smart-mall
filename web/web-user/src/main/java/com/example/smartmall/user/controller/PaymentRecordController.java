package com.example.smartmall.user.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.smartmall.common.result.Result;
import com.example.smartmall.model.entity.PaymentRecord;
import com.example.smartmall.user.service.PaymentRecordService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 用户 - 支付记录控制器
 */
@Tag(name = "用户-支付记录")
@RestController
@RequestMapping("/user/payments")
public class PaymentRecordController {

    @Resource
    private PaymentRecordService paymentRecordService;

    @Operation(summary = "查询订单的支付记录")
    @GetMapping("/order/{orderId}")
    public Result<List<PaymentRecord>> listByOrderId(@PathVariable Long orderId) {
        LambdaQueryWrapper<PaymentRecord> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(PaymentRecord::getOrderId, orderId)
                .orderByDesc(PaymentRecord::getCreatedAt);
        return Result.ok(paymentRecordService.list(wrapper));
    }

    @Operation(summary = "查询支付记录详情")
    @GetMapping("/{id}")
    public Result<PaymentRecord> getById(@PathVariable Long id) {
        return Result.ok(paymentRecordService.getById(id));
    }

    @Operation(summary = "执行付款（模拟支付宝沙箱支付）")
    @PostMapping("/{id}/pay")
    public Result<PaymentRecord> pay(@PathVariable Long id) {
        PaymentRecord record = paymentRecordService.pay(id);
        return Result.ok(record);
    }
}
