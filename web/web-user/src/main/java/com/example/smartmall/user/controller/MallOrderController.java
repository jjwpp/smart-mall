package com.example.smartmall.user.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.smartmall.common.result.Result;
import com.example.smartmall.model.entity.MallOrder;
import com.example.smartmall.model.entity.OrderItem;
import com.example.smartmall.user.service.MallOrderService;
import com.example.smartmall.user.service.OrderItemService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 用户 - 订单控制器
 */
@Tag(name = "用户-订单")
@RestController
@RequestMapping("/user/orders")
public class MallOrderController {

    @Resource
    private MallOrderService mallOrderService;

    @Resource
    private OrderItemService orderItemService;

    @Operation(summary = "分页查询我的订单")
    @GetMapping
    public Result<Page<MallOrder>> myOrders(
            @RequestParam Long userId,
            @RequestParam(defaultValue = "1") Integer pageNum,
            @RequestParam(defaultValue = "10") Integer pageSize,
            @RequestParam(required = false) String status) {
        LambdaQueryWrapper<MallOrder> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(MallOrder::getUserId, userId)
                .eq(StringUtils.hasText(status), MallOrder::getStatus, status)
                .orderByDesc(MallOrder::getCreatedAt);
        return Result.ok(mallOrderService.page(new Page<>(pageNum, pageSize), wrapper));
    }

    @Operation(summary = "查询订单详情")
    @GetMapping("/{id}")
    public Result<MallOrder> getById(@PathVariable Long id) {
        return Result.ok(mallOrderService.getById(id));
    }

    @Operation(summary = "查询订单明细列表")
    @GetMapping("/{id}/items")
    public Result<List<OrderItem>> orderItems(@PathVariable Long id) {
        LambdaQueryWrapper<OrderItem> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(OrderItem::getOrderId, id);
        return Result.ok(orderItemService.list(wrapper));
    }

    @Operation(summary = "创建订单")
    @PostMapping
    public Result<Void> create(@RequestBody MallOrder order) {
        mallOrderService.save(order);
        return Result.ok();
    }

    @Operation(summary = "取消订单")
    @PutMapping("/{id}/cancel")
    public Result<Void> cancel(@PathVariable Long id) {
        MallOrder order = new MallOrder();
        order.setId(id);
        order.setStatus("CANCELLED");
        mallOrderService.updateById(order);
        return Result.ok();
    }
}
