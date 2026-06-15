package com.example.smartmall.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 商品SKU表
 */
@Data
@TableName("product_sku")
public class ProductSku {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 商品ID */
    private Long productId;

    /** SKU名称 */
    private String skuName;

    /** SKU图片URL */
    private String imageUrl;

    /** 规格组合（JSON），例如颜色、尺寸 */
    private String specs;

    /** SKU价格 */
    private BigDecimal price;

    /** SKU库存 */
    private Integer stock;

    /** 状态：1启用，0禁用 */
    private Integer status;

    /** 创建时间 */
    private LocalDateTime createdAt;

    /** 更新时间 */
    private LocalDateTime updatedAt;
}
