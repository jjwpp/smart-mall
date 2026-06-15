package com.example.smartmall.user.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.example.smartmall.model.entity.CouponInfo;
import com.example.smartmall.model.entity.UserCoupon;

import java.util.List;

public interface UserCouponService extends IService<UserCoupon> {

    /** 查询用户可领取的优惠券 */
    List<CouponInfo> listAvailable(Long userId);

    /** 领取优惠券 */
    void receive(Long userId, Long couponId);

    /** 查询我的优惠券 */
    List<UserCoupon> listMyCoupons(Long userId);

    /** 查询订单可用的优惠券 */
    List<UserCoupon> listUsable(Long userId, java.math.BigDecimal totalAmount);
}
