package com.example.smartmall.model.enums;

import lombok.Getter;

/**
 * 用户行为类型枚举
 */
@Getter
public enum BehaviorType {

    /** 浏览商品 — 权重 1 */
    VIEW("VIEW", 1),

    /** 收藏商品 — 权重 2 */
    FAVORITE("FAVORITE", 2),

    /** 加入购物车 — 权重 3 */
    CART("CART", 3),

    /** 下单购买 — 权重 5 */
    BUY("BUY", 5);

    private final String code;
    private final int weight;

    BehaviorType(String code, int weight) {
        this.code = code;
        this.weight = weight;
    }

    /**
     * 根据行为码获取权重，未匹配返回0
     */
    public static int getWeightByCode(String code) {
        for (BehaviorType type : values()) {
            if (type.code.equalsIgnoreCase(code)) {
                return type.weight;
            }
        }
        return 0;
    }
}
