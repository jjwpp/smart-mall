package com.example.smartmall.user.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.example.smartmall.common.exception.BusinessException;
import com.example.smartmall.common.result.ResultCodeEnum;
import com.example.smartmall.model.entity.CouponInfo;
import com.example.smartmall.model.entity.UserCoupon;
import com.example.smartmall.user.mapper.CouponInfoMapper;
import com.example.smartmall.user.mapper.UserCouponMapper;
import com.example.smartmall.user.service.UserCouponService;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class UserCouponServiceImpl extends ServiceImpl<UserCouponMapper, UserCoupon> implements UserCouponService {

    @Resource
    private CouponInfoMapper couponInfoMapper;

    @Override
    public List<CouponInfo> listAvailable(Long userId) {
        LocalDateTime now = LocalDateTime.now();
        LambdaQueryWrapper<CouponInfo> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(CouponInfo::getStatus, 1)
                .le(CouponInfo::getStartTime, now)
                .ge(CouponInfo::getExpireTime, now)
                .orderByDesc(CouponInfo::getAmount);
        return couponInfoMapper.selectList(wrapper);
    }

    @Override
    @Transactional
    public void receive(Long userId, Long couponId) {
        CouponInfo coupon = couponInfoMapper.selectById(couponId);
        if (coupon == null) {
            throw new BusinessException(ResultCodeEnum.FAIL, "优惠券不存在");
        }
        if (coupon.getStatus() != 1) {
            throw new BusinessException(ResultCodeEnum.FAIL, "优惠券已下架");
        }
        if (coupon.getExpireTime().isBefore(LocalDateTime.now())) {
            throw new BusinessException(ResultCodeEnum.FAIL, "优惠券已过期");
        }
        if (coupon.getReceiveNum() >= coupon.getTotalNum()) {
            throw new BusinessException(ResultCodeEnum.FAIL, "优惠券已被抢光");
        }

        // 检查每人限领次数
        LambdaQueryWrapper<UserCoupon> countWrapper = new LambdaQueryWrapper<>();
        countWrapper.eq(UserCoupon::getUserId, userId)
                .eq(UserCoupon::getCouponId, couponId);
        long count = baseMapper.selectCount(countWrapper);
        if (count >= coupon.getPerLimit()) {
            throw new BusinessException(ResultCodeEnum.FAIL, "您已超过领取上限");
        }

        // 创建领取记录
        UserCoupon uc = new UserCoupon();
        uc.setUserId(userId);
        uc.setCouponId(couponId);
        uc.setStatus(0);
        baseMapper.insert(uc);

        // 更新已领取数量
        coupon.setReceiveNum(coupon.getReceiveNum() + 1);
        couponInfoMapper.updateById(coupon);
    }

    @Override
    public List<UserCoupon> listMyCoupons(Long userId) {
        LambdaQueryWrapper<UserCoupon> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(UserCoupon::getUserId, userId)
                .orderByDesc(UserCoupon::getReceiveTime);
        List<UserCoupon> list = baseMapper.selectList(wrapper);

        // 填充优惠券模板信息
        for (UserCoupon uc : list) {
            CouponInfo ci = couponInfoMapper.selectById(uc.getCouponId());
            if (ci != null) {
                uc.setCouponName(ci.getCouponName());
                uc.setCouponType(ci.getCouponType());
                uc.setConditionAmount(ci.getConditionAmount());
                uc.setAmount(ci.getAmount());
                uc.setExpireTime(ci.getExpireTime());
            }
            // 自动标记已过期
            if (uc.getStatus() == 0 && ci != null && ci.getExpireTime().isBefore(LocalDateTime.now())) {
                uc.setStatus(2);
                baseMapper.updateById(uc);
            }
        }
        return list;
    }

    @Override
    public List<UserCoupon> listUsable(Long userId, BigDecimal totalAmount) {
        LocalDateTime now = LocalDateTime.now();
        LambdaQueryWrapper<UserCoupon> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(UserCoupon::getUserId, userId)
                .eq(UserCoupon::getStatus, 0);
        List<UserCoupon> list = baseMapper.selectList(wrapper);

        List<UserCoupon> usable = new ArrayList<>();
        for (UserCoupon uc : list) {
            CouponInfo ci = couponInfoMapper.selectById(uc.getCouponId());
            if (ci == null || ci.getStatus() != 1) continue;
            if (ci.getExpireTime().isBefore(now)) {
                // 自动标记过期
                uc.setStatus(2);
                baseMapper.updateById(uc);
                continue;
            }
            // 门槛检查
            if (totalAmount.compareTo(ci.getConditionAmount()) >= 0) {
                uc.setCouponName(ci.getCouponName());
                uc.setCouponType(ci.getCouponType());
                uc.setConditionAmount(ci.getConditionAmount());
                uc.setAmount(ci.getAmount());
                uc.setExpireTime(ci.getExpireTime());
                usable.add(uc);
            }
        }
        usable.sort((a, b) -> b.getAmount().compareTo(a.getAmount()));
        return usable;
    }
}
