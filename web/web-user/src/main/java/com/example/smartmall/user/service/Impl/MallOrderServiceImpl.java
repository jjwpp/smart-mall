package com.example.smartmall.user.service.Impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.example.smartmall.common.exception.BusinessException;
import com.example.smartmall.common.result.ResultCodeEnum;
import com.example.smartmall.model.entity.*;
import com.example.smartmall.user.mapper.*;
import com.example.smartmall.user.service.MallOrderService;
import jakarta.annotation.Resource;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

@Service
public class MallOrderServiceImpl extends ServiceImpl<MallOrderMapper, MallOrder> implements MallOrderService {

    private static final Logger log = LoggerFactory.getLogger(MallOrderServiceImpl.class);

    @Resource
    private CartItemMapper cartItemMapper;

    @Resource
    private UserAddressMapper userAddressMapper;

    @Resource
    private ProductMapper productMapper;

    @Resource
    private ProductSkuMapper productSkuMapper;

    @Resource
    private OrderItemMapper orderItemMapper;

    @Resource
    private PaymentRecordMapper paymentRecordMapper;

    @Resource
    private UserCouponMapper userCouponMapper;

    @Resource
    private CouponInfoMapper couponInfoMapper;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public MallOrder checkout(Long userId, Long addressId, Long couponId) {
        // 1. 获取购物车中已勾选的商品
        List<CartItem> cartItems = cartItemMapper.selectList(
                new LambdaQueryWrapper<CartItem>()
                        .eq(CartItem::getUserId, userId)
                        .eq(CartItem::getSelected, 1));
        if (cartItems.isEmpty()) {
            throw new BusinessException(ResultCodeEnum.FAIL, "购物车是空的，请先加入商品");
        }

        // 2. 获取收货地址
        UserAddress address;
        if (addressId != null) {
            address = userAddressMapper.selectById(addressId);
            if (address == null || !address.getUserId().equals(userId)) {
                throw new BusinessException(ResultCodeEnum.FAIL, "收货地址不存在");
            }
        } else {
            // 优先取默认地址
            List<UserAddress> addresses = userAddressMapper.selectList(
                    new LambdaQueryWrapper<UserAddress>()
                            .eq(UserAddress::getUserId, userId)
                            .eq(UserAddress::getIsDefault, 1));
            if (addresses.isEmpty()) {
                addresses = userAddressMapper.selectList(
                        new LambdaQueryWrapper<UserAddress>()
                                .eq(UserAddress::getUserId, userId));
            }
            if (addresses.isEmpty()) {
                throw new BusinessException(ResultCodeEnum.FAIL, "请先添加收货地址");
            }
            address = addresses.get(0);
        }

        // 3. 构建订单明细并计算金额
        List<OrderItem> orderItems = new ArrayList<>();
        BigDecimal totalAmount = BigDecimal.ZERO;

        for (CartItem ci : cartItems) {
            Product product = productMapper.selectById(ci.getProductId());
            if (product == null || product.getStatus() != 1) {
                log.warn("商品 #{} 不存在或已下架，跳过", ci.getProductId());
                continue;
            }

            OrderItem oi = new OrderItem();
            oi.setProductId(ci.getProductId());
            oi.setProductName(product.getName());
            oi.setQuantity(ci.getQuantity() != null ? ci.getQuantity() : 1);

            BigDecimal price = product.getPrice();
            if (ci.getSkuId() != null) {
                oi.setSkuId(ci.getSkuId());
                ProductSku sku = productSkuMapper.selectById(ci.getSkuId());
                if (sku != null) {
                    oi.setSkuName(sku.getSkuName());
                    if (sku.getPrice() != null) {
                        price = sku.getPrice();
                    }
                }
            }
            oi.setProductPrice(price);
            totalAmount = totalAmount.add(price.multiply(BigDecimal.valueOf(oi.getQuantity())));
            orderItems.add(oi);
        }

        if (orderItems.isEmpty()) {
            throw new BusinessException(ResultCodeEnum.FAIL, "购物车中没有有效商品");
        }

        // 4. 处理优惠券
        BigDecimal discountAmount = BigDecimal.ZERO;
        UserCoupon usedCoupon = null;
        if (couponId != null) {
            UserCoupon uc = userCouponMapper.selectById(couponId);
            if (uc == null || !uc.getUserId().equals(userId)) {
                throw new BusinessException(ResultCodeEnum.FAIL, "优惠券不存在");
            }
            if (uc.getStatus() != 0) {
                throw new BusinessException(ResultCodeEnum.FAIL, "优惠券已使用或已过期");
            }
            CouponInfo coupon = couponInfoMapper.selectById(uc.getCouponId());
            if (coupon == null || coupon.getStatus() != 1) {
                throw new BusinessException(ResultCodeEnum.FAIL, "优惠券已失效");
            }
            if (coupon.getExpireTime().isBefore(LocalDateTime.now())) {
                throw new BusinessException(ResultCodeEnum.FAIL, "优惠券已过期");
            }
            if (totalAmount.compareTo(coupon.getConditionAmount()) < 0) {
                throw new BusinessException(ResultCodeEnum.FAIL,
                        "未满 ¥" + coupon.getConditionAmount() + "，无法使用该优惠券");
            }
            discountAmount = coupon.getAmount();
            if (discountAmount.compareTo(totalAmount) > 0) {
                discountAmount = totalAmount; // 优惠金额不能超过订单总额
            }
            usedCoupon = uc;
        }

        BigDecimal payAmount = totalAmount.subtract(discountAmount);

        // 5. 生成订单号
        String orderNo = "SM" + System.currentTimeMillis() +
                String.format("%04d", new Random().nextInt(10000));

        // 创建订单
        MallOrder order = new MallOrder();
        order.setOrderNo(orderNo);
        order.setUserId(userId);
        order.setAddressId(address.getId());
        order.setTotalAmount(totalAmount);
        order.setPayAmount(payAmount);
        order.setStatus("PENDING_PAYMENT");
        baseMapper.insert(order);

        // 保存订单明细
        for (OrderItem oi : orderItems) {
            oi.setOrderId(order.getId());
            orderItemMapper.insert(oi);
        }

        // 标记优惠券已使用
        if (usedCoupon != null) {
            usedCoupon.setStatus(1);
            usedCoupon.setUseTime(LocalDateTime.now());
            usedCoupon.setOrderId(order.getId());
            userCouponMapper.updateById(usedCoupon);
            log.info("优惠券已使用: couponId={} discount={}", usedCoupon.getCouponId(), discountAmount);
        }

        // 创建支付记录（应付金额 = 优惠后金额）
        PaymentRecord paymentRecord = new PaymentRecord();
        paymentRecord.setOrderId(order.getId());
        paymentRecord.setPaymentNo("PAY" + System.currentTimeMillis());
        paymentRecord.setChannel("ALIPAY_SANDBOX");
        paymentRecord.setAmount(payAmount);
        paymentRecord.setStatus("UNPAID");
        paymentRecordMapper.insert(paymentRecord);

        // 清空购物车中已结算的商品（仅删除勾选的，保留未勾选的）
        cartItemMapper.delete(new LambdaQueryWrapper<CartItem>()
                .eq(CartItem::getUserId, userId)
                .eq(CartItem::getSelected, 1));

        log.info("订单创建成功: {} userId={} 金额={} 件数={}", orderNo, userId, totalAmount, orderItems.size());
        return order;
    }
}
