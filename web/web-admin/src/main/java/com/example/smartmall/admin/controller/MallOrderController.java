package com.example.smartmall.admin.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.smartmall.common.api.ApiResponse;
import com.example.smartmall.model.entity.MallOrder;
import com.example.smartmall.admin.service.MallOrderService;
import org.springframework.web.bind.annotation.*;

/**
 * 管理员 - 订单管理控制器
 */
@RestController
@RequestMapping("/admin/orders")
public class MallOrderController {

    private final MallOrderService mallOrderService;

    public MallOrderController(MallOrderService mallOrderService) {
        this.mallOrderService = mallOrderService;
    }

    /** 分页查询订单列表 */
    @GetMapping
    public ApiResponse<Page<MallOrder>> list(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String orderNo) {
        LambdaQueryWrapper<MallOrder> wrapper = new LambdaQueryWrapper<>();
        if (status != null && !status.isBlank()) {
            wrapper.eq(MallOrder::getStatus, status);
        }
        if (orderNo != null && !orderNo.isBlank()) {
            wrapper.eq(MallOrder::getOrderNo, orderNo);
        }
        wrapper.orderByDesc(MallOrder::getCreatedAt);
        return ApiResponse.ok(mallOrderService.page(new Page<>(page, size), wrapper));
    }

    /** 根据ID查询订单 */
    @GetMapping("/{id}")
    public ApiResponse<MallOrder> getById(@PathVariable Long id) {
        return ApiResponse.ok(mallOrderService.getById(id));
    }

    /** 更新订单状态 */
    @PatchMapping("/{id}/status")
    public ApiResponse<Void> updateStatus(@PathVariable Long id, @RequestParam String status) {
        MallOrder order = new MallOrder();
        order.setId(id);
        order.setStatus(status);
        mallOrderService.updateById(order);
        return ApiResponse.ok();
    }
}
