package com.example.smartmall.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 优惠券模板表
 */
@Data
@TableName("coupon_info")
public class CouponInfo {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 优惠券名称 */
    private String couponName;

    /** 类型：1满减券 */
    private Integer couponType;

    /** 使用门槛金额 */
    private BigDecimal conditionAmount;

    /** 优惠金额 */
    private BigDecimal amount;

    /** 发行总量 */
    private Integer totalNum;

    /** 已领取数量 */
    private Integer receiveNum;

    /** 每人限领次数 */
    private Integer perLimit;

    /** 开始时间 */
    private LocalDateTime startTime;

    /** 过期时间 */
    private LocalDateTime expireTime;

    /** 状态：0禁用 1启用 */
    private Integer status;

    /** 创建时间 */
    private LocalDateTime createTime;

    /** 更新时间 */
    private LocalDateTime updatedAt;
}
