package com.example.smartmall.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 购物车表
 */
@Data
@TableName("cart_item")
public class CartItem {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 用户ID */
    private Long userId;

    /** 商品ID */
    private Long productId;

    /** SKU ID */
    private Long skuId;

    /** 购买数量 */
    private Integer quantity;

    /** 是否选中：1是，0否 */
    private Integer selected;

    /** 创建时间 */
    private LocalDateTime createdAt;

    /** 更新时间 */
    private LocalDateTime updatedAt;

    // ==================== 以下为展示字段（不映射数据库） ====================

    /** 商品名称 */
    @TableField(exist = false)
    private String productName;

    /** SKU 名称 */
    @TableField(exist = false)
    private String skuName;

    /** 商品价格（取SKU价格，若无SKU则取商品默认价格） */
    @TableField(exist = false)
    private BigDecimal productPrice;

    /** 封面图URL（商品主图） */
    @TableField(exist = false)
    private String coverUrl;

    /** SKU图片URL（优先于coverUrl显示） */
    @TableField(exist = false)
    private String skuImageUrl;
}
