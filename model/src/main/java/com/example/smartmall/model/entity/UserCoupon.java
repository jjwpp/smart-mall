package com.example.smartmall.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 用户优惠券表
 */
@Data
@TableName("user_coupon")
public class UserCoupon {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 用户ID */
    private Long userId;

    /** 优惠券ID */
    private Long couponId;

    /** 状态：0未使用，1已使用，2已过期 */
    private Integer status;

    /** 领取时间 */
    private LocalDateTime receiveTime;

    /** 使用时间 */
    private LocalDateTime useTime;

    /** 使用的订单ID */
    private Long orderId;

    /** 更新时间 */
    private LocalDateTime updatedAt;

    // ==================== 展示字段 ====================

    /** 优惠券名称 */
    @TableField(exist = false)
    private String couponName;

    /** 优惠券类型 */
    @TableField(exist = false)
    private Integer couponType;

    /** 使用门槛 */
    @TableField(exist = false)
    private BigDecimal conditionAmount;

    /** 优惠金额 */
    @TableField(exist = false)
    private BigDecimal amount;

    /** 过期时间 */
    @TableField(exist = false)
    private LocalDateTime expireTime;
}
