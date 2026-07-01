package com.example.smartmall.user.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.example.smartmall.model.entity.UserBehavior;

/**
 * 用户行为服务接口
 */
public interface UserBehaviorService extends IService<UserBehavior> {

    /**
     * 记录用户行为并更新 Redis 偏好分数
     *
     * @param userId       用户ID
     * @param productId    商品ID
     * @param categoryId   商品所属类目ID
     * @param behaviorType 行为类型
     */
    void record(Long userId, Long productId, Long categoryId, String behaviorType);
}
