package com.example.smartmall.admin.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.smartmall.admin.service.MallOrderService;
import com.example.smartmall.common.result.Result;
import com.example.smartmall.model.entity.MallOrder;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.*;

/**
 * 管理员 - 订单管理控制器
 */
@Tag(name = "订单管理")
@RestController
@RequestMapping("/admin/orders")
public class MallOrderController {

    @Resource
    private MallOrderService mallOrderService;

    @Operation(summary = "分页查询订单列表")
    @GetMapping
    public Result<Page<MallOrder>> page(
            @RequestParam(defaultValue = "1") Integer pageNum,
            @RequestParam(defaultValue = "10") Integer pageSize,
            @RequestParam(required = false) String orderNo,
            @RequestParam(required = false) String status) {
        LambdaQueryWrapper<MallOrder> wrapper = new LambdaQueryWrapper<>();
        wrapper.like(StringUtils.hasText(orderNo), MallOrder::getOrderNo, orderNo)
                .eq(StringUtils.hasText(status), MallOrder::getStatus, status)
                .orderByDesc(MallOrder::getCreatedAt);
        return Result.ok(mallOrderService.page(new Page<>(pageNum, pageSize), wrapper));
    }

    @Operation(summary = "查询订单详情")
    @GetMapping("/{id}")
    public Result<MallOrder> getById(@PathVariable Long id) {
        return Result.ok(mallOrderService.getById(id));
    }

    @Operation(summary = "更新订单状态")
    @PutMapping("/{id}/status")
    public Result<Void> updateStatus(@PathVariable Long id, @RequestParam String status) {
        MallOrder order = new MallOrder();
        order.setId(id);
        order.setStatus(status);
        mallOrderService.updateById(order);
        return Result.ok();
    }

    @Operation(summary = "删除订单")
    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        mallOrderService.removeById(id);
        return Result.ok();
    }
}
