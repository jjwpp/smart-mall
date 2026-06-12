package com.example.smartmall.admin.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.smartmall.admin.service.AfterSaleService;
import com.example.smartmall.common.result.Result;
import com.example.smartmall.model.entity.AfterSale;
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

    @Operation(summary = "分页查询售后列表")
    @GetMapping
    public Result<Page<AfterSale>> page(
            @RequestParam(defaultValue = "1") Integer pageNum,
            @RequestParam(defaultValue = "10") Integer pageSize,
            @RequestParam(required = false) String afterSaleNo,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String type,
            @RequestParam(required = false) Long userId) {
        LambdaQueryWrapper<AfterSale> wrapper = new LambdaQueryWrapper<>();
        wrapper.like(StringUtils.hasText(afterSaleNo), AfterSale::getAfterSaleNo, afterSaleNo)
                .eq(StringUtils.hasText(status), AfterSale::getStatus, status)
                .eq(StringUtils.hasText(type), AfterSale::getType, type)
                .eq(userId != null, AfterSale::getUserId, userId)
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

    @Operation(summary = "审核通过")
    @PutMapping("/{id}/approve")
    public Result<Void> approve(@PathVariable Long id, @RequestParam Long reviewedBy) {
        AfterSale afterSale = afterSaleService.getById(id);
        if (afterSale == null) {
            return Result.fail(701, "售后单不存在");
        }
        if (!"PENDING_REVIEW".equals(afterSale.getStatus())) {
            return Result.fail(702, "当前状态不允许此操作，仅待审核状态可审核");
        }

        AfterSale update = new AfterSale();
        update.setId(id);
        update.setStatus("APPROVED");
        update.setReviewedBy(reviewedBy);
        update.setReviewedAt(LocalDateTime.now());
        afterSaleService.updateById(update);
        return Result.ok();
    }

    @Operation(summary = "审核驳回")
    @PutMapping("/{id}/reject")
    public Result<Void> reject(@PathVariable Long id,
                               @RequestParam String rejectReason,
                               @RequestParam Long reviewedBy) {
        AfterSale afterSale = afterSaleService.getById(id);
        if (afterSale == null) {
            return Result.fail(701, "售后单不存在");
        }
        if (!"PENDING_REVIEW".equals(afterSale.getStatus())) {
            return Result.fail(702, "当前状态不允许此操作，仅待审核状态可驳回");
        }

        AfterSale update = new AfterSale();
        update.setId(id);
        update.setStatus("REJECTED");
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

        AfterSale update = new AfterSale();
        update.setId(id);
        update.setStatus("COMPLETED");
        afterSaleService.updateById(update);
        return Result.ok();
    }
}
