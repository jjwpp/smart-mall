package com.example.smartmall.user.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.example.smartmall.model.entity.MallOrder;

public interface MallOrderService extends IService<MallOrder> {

    /**
     * 结算：将购物车商品生成订单
     *
     * @param userId    用户ID
     * @param addressId 收货地址ID（可为null，自动取默认地址）
     * @param couponId  优惠券ID（可为null，不使用优惠券）
     * @return 创建的订单
     */
    MallOrder checkout(Long userId, Long addressId, Long couponId);
}
