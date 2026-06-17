package com.example.smartmall.admin.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.smartmall.admin.service.AfterSaleService;
import com.example.smartmall.admin.service.MallOrderService;
import com.example.smartmall.admin.service.PaymentRecordService;
import com.example.smartmall.common.result.Result;
import com.example.smartmall.model.entity.AfterSale;
import com.example.smartmall.model.entity.MallOrder;
import com.example.smartmall.model.entity.PaymentRecord;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;

/**
 * 管理员 - 售后管理控制器
 */
@Tag(name = "售后管理")
@RestController
@RequestMapping("/admin/after-sales")
public class AfterSaleController {

    @Resource
    private AfterSaleService afterSaleService;

    @Resource
    private MallOrderService mallOrderService;

    @Resource
    private PaymentRecordService paymentRecordService;

    @Operation(summary = "分页查询售后列表")
    @GetMapping
    public Result<Page<AfterSale>> page(
            @RequestParam(defaultValue = "1") Integer pageNum,
            @RequestParam(defaultValue = "10") Integer pageSize,
            @RequestParam(required = false) String afterSaleNo,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String type,
            @RequestParam(required = false) Long userId,
            @RequestParam(required = false) String startTime,
            @RequestParam(required = false) String endTime) {
        LambdaQueryWrapper<AfterSale> wrapper = new LambdaQueryWrapper<>();
        wrapper.like(StringUtils.hasText(afterSaleNo), AfterSale::getAfterSaleNo, afterSaleNo)
                .eq(StringUtils.hasText(status), AfterSale::getStatus, status)
                .eq(StringUtils.hasText(type), AfterSale::getType, type)
                .eq(userId != null, AfterSale::getUserId, userId)
                .ge(StringUtils.hasText(startTime), AfterSale::getCreatedAt, startTime)
                .le(StringUtils.hasText(endTime), AfterSale::getCreatedAt, endTime)
                .orderByDesc(AfterSale::getCreatedAt);
        return Result.ok(afterSaleService.page(new Page<>(pageNum, pageSize), wrapper));
    }

    @Operation(summary = "查询售后详情")
    @GetMapping("/{id}")
    public Result<AfterSale> getById(@PathVariable Long id) {
        AfterSale afterSale = afterSaleService.getById(id);
        if (afterSale == null) {
            return Result.fail(701, "售后单不存在");
        }
        return Result.ok(afterSale);
    }

    @Operation(summary = "审核售后（通过/拒绝）")
    @PutMapping("/{id}/audit")
    public Result<Void> audit(@PathVariable Long id,
                              @RequestParam String status,
                              @RequestParam(required = false) String rejectReason,
                              @RequestParam Long reviewedBy) {
        AfterSale afterSale = afterSaleService.getById(id);
        if (afterSale == null) {
            return Result.fail(701, "售后单不存在");
        }
        if (!"PENDING_REVIEW".equals(afterSale.getStatus())) {
            return Result.fail(702, "当前状态不允许此操作，仅待审核状态可审核");
        }
        if ("REJECTED".equals(status) && !StringUtils.hasText(rejectReason)) {
            return Result.fail(702, "驳回必须填写拒绝原因");
        }
        if (!"APPROVED".equals(status) && !"REJECTED".equals(status)) {
            return Result.fail(702, "审核状态只能是 APPROVED 或 REJECTED");
        }

        AfterSale update = new AfterSale();
        update.setId(id);
        update.setStatus(status);
        update.setRejectReason(rejectReason);
        update.setReviewedBy(reviewedBy);
        update.setReviewedAt(LocalDateTime.now());
        afterSaleService.updateById(update);
        return Result.ok();
    }

    @Operation(summary = "完成售后")
    @PutMapping("/{id}/complete")
    public Result<Void> complete(@PathVariable Long id) {
        AfterSale afterSale = afterSaleService.getById(id);
        if (afterSale == null) {
            return Result.fail(701, "售后单不存在");
        }
        if (!"APPROVED".equals(afterSale.getStatus())) {
            return Result.fail(702, "当前状态不允许此操作，仅已通过状态可完成");
        }

        // 1. 更新售后单状态
        AfterSale update = new AfterSale();
        update.setId(id);
        update.setStatus("COMPLETED");
        afterSaleService.updateById(update);

        // 2. 同步更新关联订单状态为已退款
        MallOrder orderUpdate = new MallOrder();
        orderUpdate.setId(afterSale.getOrderId());
        orderUpdate.setStatus("REFUNDED");
        mallOrderService.updateById(orderUpdate);

        // 3. 同步更新支付记录状态为已退款
        LambdaUpdateWrapper<PaymentRecord> paymentWrapper = new LambdaUpdateWrapper<>();
        paymentWrapper.eq(PaymentRecord::getOrderId, afterSale.getOrderId())
                      .set(PaymentRecord::getStatus, "REFUNDED");
        paymentRecordService.update(paymentWrapper);

        return Result.ok();
    }
}
