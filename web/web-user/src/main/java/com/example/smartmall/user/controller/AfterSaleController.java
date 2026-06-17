package com.example.smartmall.user.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.smartmall.common.result.Result;
import com.example.smartmall.model.entity.AfterSale;
import com.example.smartmall.model.entity.MallOrder;
import com.example.smartmall.user.mapper.MallOrderMapper;
import com.example.smartmall.user.service.AfterSaleService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.concurrent.ThreadLocalRandom;

/**
 * 用户 - 售后申请控制器
 */
@Tag(name = "用户-售后")
@RestController
@RequestMapping("/user/after-sales")
public class AfterSaleController {

    @Resource
    private AfterSaleService afterSaleService;

    @Resource
    private MallOrderMapper mallOrderMapper;

    @Operation(summary = "分页查询我的售后")
    @GetMapping
    public Result<Page<AfterSale>> myAfterSales(
            @RequestParam Long userId,
            @RequestParam(defaultValue = "1") Integer pageNum,
            @RequestParam(defaultValue = "10") Integer pageSize,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) Long orderId) {
        LambdaQueryWrapper<AfterSale> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(AfterSale::getUserId, userId)
                .eq(orderId != null, AfterSale::getOrderId, orderId)
                .eq(StringUtils.hasText(status), AfterSale::getStatus, status)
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

    @Operation(summary = "提交售后申请")
    @PostMapping
    public Result<Void> create(@RequestBody AfterSale afterSale) {
        // 1. 校验订单状态：只有已完成的订单可以申请售后
        MallOrder order = mallOrderMapper.selectById(afterSale.getOrderId());
        if (order == null) {
            return Result.fail(701, "订单不存在");
        }
        if (!"COMPLETED".equals(order.getStatus())) {
            return Result.fail(702, "仅已完成的订单可申请售后");
        }
        // 校验归属
        if (!order.getUserId().equals(afterSale.getUserId())) {
            return Result.fail(702, "无权操作该订单");
        }

        // 2. 检查同一订单商品是否已有售后申请
        LambdaQueryWrapper<AfterSale> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(AfterSale::getOrderId, afterSale.getOrderId())
                .eq(AfterSale::getOrderItemId, afterSale.getOrderItemId())
                .notIn(AfterSale::getStatus, "REJECTED", "CANCELLED", "COMPLETED");
        if (afterSaleService.count(wrapper) > 0) {
            return Result.fail(704, "该商品已有进行中的售后申请");
        }

        // 3. 自动生成售后单号
        String now = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMddHHmmss"));
        int random = ThreadLocalRandom.current().nextInt(1000, 10000);
        afterSale.setAfterSaleNo("AS" + now + random);

        // 4. 设置初始状态
        afterSale.setStatus("PENDING_REVIEW");
        afterSale.setType(afterSale.getType() != null ? afterSale.getType() : "REFUND_ONLY");

        afterSaleService.save(afterSale);
        return Result.ok();
    }

    @Operation(summary = "取消售后申请")
    @PutMapping("/{id}/cancel")
    public Result<Void> cancel(@PathVariable Long id, @RequestParam Long userId) {
        AfterSale afterSale = afterSaleService.getById(id);
        if (afterSale == null) {
            return Result.fail(701, "售后单不存在");
        }
        if (!afterSale.getUserId().equals(userId)) {
            return Result.fail(702, "无权操作该售后单");
        }
        if (!"PENDING_REVIEW".equals(afterSale.getStatus())) {
            return Result.fail(702, "当前状态不允许取消，仅待审核状态可取消");
        }

        AfterSale update = new AfterSale();
        update.setId(id);
        update.setStatus("CANCELLED");
        afterSaleService.updateById(update);
        return Result.ok();
    }
}
