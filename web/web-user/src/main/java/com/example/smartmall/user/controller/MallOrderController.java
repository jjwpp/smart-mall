package com.example.smartmall.user.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.smartmall.common.api.ApiResponse;
import com.example.smartmall.model.entity.MallOrder;
import com.example.smartmall.user.service.MallOrderService;
import org.springframework.web.bind.annotation.*;

/**
 * 用户 - 订单控制器
 */
@RestController
@RequestMapping("/user/orders")
public class MallOrderController {

    private final MallOrderService mallOrderService;

    public MallOrderController(MallOrderService mallOrderService) {
        this.mallOrderService = mallOrderService;
    }

    /** 分页查询用户订单 */
    @GetMapping
    public ApiResponse<Page<MallOrder>> list(
            @RequestParam Long userId,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) String status) {
        LambdaQueryWrapper<MallOrder> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(MallOrder::getUserId, userId);
        if (status != null && !status.isBlank()) {
            wrapper.eq(MallOrder::getStatus, status);
        }
        wrapper.orderByDesc(MallOrder::getCreatedAt);
        return ApiResponse.ok(mallOrderService.page(new Page<>(page, size), wrapper));
    }

    /** 根据ID查询订单 */
    @GetMapping("/{id}")
    public ApiResponse<MallOrder> getById(@PathVariable Long id) {
        return ApiResponse.ok(mallOrderService.getById(id));
    }

    /** 创建订单 */
    @PostMapping
    public ApiResponse<MallOrder> create(@RequestBody MallOrder order) {
        order.setStatus("PENDING_PAYMENT");
        mallOrderService.save(order);
        return ApiResponse.ok(order);
    }

    /** 取消订单 */
    @PatchMapping("/{id}/cancel")
    public ApiResponse<Void> cancel(@PathVariable Long id) {
        MallOrder order = new MallOrder();
        order.setId(id);
        order.setStatus("CANCELLED");
        mallOrderService.updateById(order);
        return ApiResponse.ok();
    }
}
