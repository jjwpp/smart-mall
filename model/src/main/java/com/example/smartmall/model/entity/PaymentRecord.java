package com.example.smartmall.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 支付记录表
 */
@Data
@TableName("payment_record")
public class PaymentRecord {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 订单ID */
    private Long orderId;

    /** 支付流水号 */
    private String paymentNo;

    /** 支付宝交易号 */
    private String tradeNo;

    /** 支付渠道 */
    private String channel;

    /** 支付金额 */
    private BigDecimal amount;

    /** 支付状态 */
    private String status;

    /** 支付完成时间 */
    private LocalDateTime paidAt;

    /** 支付宝二维码 URL */
    private String qrCode;

    /** 二维码过期时间 */
    private LocalDateTime qrCodeExpireTime;

    /** 创建时间 */
    private LocalDateTime createdAt;

    /** 更新时间 */
    private LocalDateTime updatedAt;
}
