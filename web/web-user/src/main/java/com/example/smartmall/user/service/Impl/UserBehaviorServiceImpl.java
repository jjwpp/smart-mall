package com.example.smartmall.user.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.example.smartmall.model.entity.UserBehavior;
import com.example.smartmall.model.enums.BehaviorType;
import com.example.smartmall.user.mapper.UserBehaviorMapper;
import com.example.smartmall.user.service.UserBehaviorService;
import jakarta.annotation.Resource;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

/**
 * 用户行为服务实现
 *
 * 职责：
 * 1. 将行为记录写入 MySQL（异步分析/回溯使用）
 * 2. 实时更新 Redis Sorted Set 中的用户-类目偏好分数
 */
@Service
public class UserBehaviorServiceImpl extends ServiceImpl<UserBehaviorMapper, UserBehavior> implements UserBehaviorService {

    private static final Logger log = LoggerFactory.getLogger(UserBehaviorServiceImpl.class);

    /** Redis Key 模板: user:{userId}:category_score */
    private static final String CATEGORY_SCORE_KEY = "user:%d:category_score";

    @Resource
    private StringRedisTemplate stringRedisTemplate;

    @Override
    public void record(Long userId, Long productId, Long categoryId, String behaviorType) {
        // ========== 1. MySQL 持久化 ==========
        UserBehavior behavior = new UserBehavior();
        behavior.setUserId(userId);
        behavior.setProductId(productId);
        behavior.setBehaviorType(behaviorType.toUpperCase());
        behavior.setCreateTime(LocalDateTime.now());
        this.save(behavior);

        // ========== 2. Redis 实时更新 ==========
        if (categoryId == null) {
            log.warn("类目ID为空，跳过Redis偏好更新 userId={} productId={}", userId, productId);
            return;
        }

        int weight = BehaviorType.getWeightByCode(behaviorType);
        if (weight == 0) {
            log.warn("未识别的行为类型: {}", behaviorType);
            return;
        }

        String redisKey = String.format(CATEGORY_SCORE_KEY, userId);
        // ZINCRBY: 对 categoryId 对应的 member 增加权重分数
        stringRedisTemplate.opsForZSet().incrementScore(redisKey, String.valueOf(categoryId), weight);

        log.debug("用户偏好更新: userId={} categoryId={} behavior={} weight={}", userId, categoryId, behaviorType, weight);
    }
}
