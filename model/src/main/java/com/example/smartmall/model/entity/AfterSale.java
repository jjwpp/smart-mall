package com.example.smartmall.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 售后申请表
 */
@Data
@TableName("after_sale")
public class AfterSale {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 售后单号 */
    private String afterSaleNo;

    /** 申请用户ID */
    private Long userId;

    /** 关联订单ID */
    private Long orderId;

    /** 订单商品ID */
    private Long orderItemId;

    /** 售后类型：RETURN_REFUND退货退款，REFUND_ONLY仅退款 */
    private String type;

    /** 申请原因 */
    private String reason;

    /** 问题描述 */
    private String description;

    /** 凭证图片JSON数组 */
    private String imageUrls;

    /** 退款金额 */
    private BigDecimal refundAmount;

    /** 售后状态：PENDING_REVIEW待审核，APPROVED已通过，REJECTED已驳回，CANCELLED已取消，COMPLETED已完成 */
    private String status;

    /** 驳回原因 */
    private String rejectReason;

    /** 审核人ID */
    private Long reviewedBy;

    /** 审核时间 */
    private LocalDateTime reviewedAt;

    /** 创建时间 */
    private LocalDateTime createdAt;

    /** 更新时间 */
    private LocalDateTime updatedAt;
}
