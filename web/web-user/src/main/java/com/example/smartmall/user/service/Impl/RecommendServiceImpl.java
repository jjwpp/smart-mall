package com.example.smartmall.user.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.smartmall.model.entity.Product;
import com.example.smartmall.model.entity.UserBehavior;
import com.example.smartmall.user.mapper.ProductMapper;
import com.example.smartmall.user.service.RecommendService;
import com.example.smartmall.user.service.UserBehaviorService;
import jakarta.annotation.Resource;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

/**
 * 商品推荐服务实现
 *
 * 推荐算法（轻量级、无机器学习）：
 *
 *   ① 从 Redis Sorted Set 获取用户偏好 Top3 类目
 *   ② 查询这些类目下的在售商品
 *   ③ 按销量降序 → 更新时间降序 排列
 *   ④ 排除用户已购买的商品
 *   ⑤ 返回 Top N 推荐结果
 *
 * 缓存策略：
 *   推荐结果缓存 10 分钟（Redis Key: recommend:user:{userId}）
 *   缓存为 JSON 数组，存储 productId 列表
 */
@Service
public class RecommendServiceImpl implements RecommendService {

    private static final Logger log = LoggerFactory.getLogger(RecommendServiceImpl.class);

    /** 偏好类目得分 Redis Key 模板 */
    private static final String CATEGORY_SCORE_KEY = "user:%d:category_score";

    /** 推荐结果缓存 Key 模板 */
    private static final String RECOMMEND_CACHE_KEY = "recommend:user:%d";

    /** 推荐缓存 TTL（分钟） */
    private static final long CACHE_TTL_MINUTES = 10;

    /** 偏好类目取 Top N */
    private static final int TOP_CATEGORIES = 3;

    /** 默认返回数量 */
    private static final int DEFAULT_LIMIT = 10;

    /** 候选池最大数量（提高排序质量） */
    private static final int CANDIDATE_POOL_SIZE = 100;

    @Resource
    private StringRedisTemplate stringRedisTemplate;

    @Resource
    private ProductMapper productMapper;

    @Resource
    private UserBehaviorService userBehaviorService;

    @Override
    public List<Product> recommend(Long userId, int limit) {
        if (userId == null) {
            return getHotProducts(limit);
        }

        int finalLimit = limit > 0 ? limit : DEFAULT_LIMIT;

        try {
            // ===== Step 0: 尝试从缓存读取 =====
            String cacheKey = String.format(RECOMMEND_CACHE_KEY, userId);
            List<Product> cached = getFromCache(cacheKey);
            if (cached != null) {
                log.debug("推荐命中缓存: userId={}", userId);
                return cached.size() > finalLimit ? cached.subList(0, finalLimit) : cached;
            }

            // ===== Step 1: 获取用户偏好 Top3 类目 =====
            String scoreKey = String.format(CATEGORY_SCORE_KEY, userId);
            Set<String> topCategoryIds = stringRedisTemplate.opsForZSet()
                    .reverseRange(scoreKey, 0, TOP_CATEGORIES - 1);

            List<Product> recommended;
            if (topCategoryIds == null || topCategoryIds.isEmpty()) {
                // 冷启动：无行为数据 → 返回热销商品
                log.debug("用户 {} 无偏好数据，返回热销商品", userId);
                recommended = getHotProducts(finalLimit);
            } else {
                List<Long> categoryIdList = topCategoryIds.stream()
                        .map(Long::valueOf)
                        .collect(Collectors.toList());
                log.debug("用户 {} 偏好类目: {}", userId, categoryIdList);

                // ===== Step 2: 查询候选商品池 =====
                List<Product> candidates = getCandidates(categoryIdList, userId);
                log.debug("候选池大小: {}", candidates.size());

                // ===== Step 3 & 4: 排序 & 排除已购买 =====
                recommended = rankAndFilter(candidates, userId, finalLimit);
            }

            // ===== Step 5: 写入缓存 =====
            saveToCache(cacheKey, recommended);

            return recommended;
        } catch (Exception e) {
            log.warn("推荐计算失败，降级到热销商品: userId={} error={}", userId, e.getMessage());
            return getHotProducts(finalLimit);
        }
    }

    // ==================== 私有方法 ====================

    /**
     * 从缓存获取推荐商品ID列表，再查DB还原完整商品
     */
    private List<Product> getFromCache(String cacheKey) {
        String cached = stringRedisTemplate.opsForValue().get(cacheKey);
        if (cached == null || cached.isEmpty()) return null;

        List<Long> ids = Arrays.stream(cached.split(","))
                .map(Long::valueOf)
                .collect(Collectors.toList());
        if (ids.isEmpty()) return Collections.emptyList();

        List<Product> products = productMapper.selectBatchIds(ids);
        // 按缓存顺序排序
        Map<Long, Product> map = products.stream()
                .collect(Collectors.toMap(Product::getId, p -> p, (a, b) -> a));
        return ids.stream()
                .map(map::get)
                .filter(Objects::nonNull)
                .collect(Collectors.toList());
    }

    /**
     * 将推荐结果写入缓存（仅存 ID 列表，减少 Redis 内存占用）
     */
    private void saveToCache(String cacheKey, List<Product> products) {
        if (products == null || products.isEmpty()) return;
        String ids = products.stream()
                .map(p -> String.valueOf(p.getId()))
                .collect(Collectors.joining(","));
        stringRedisTemplate.opsForValue().set(cacheKey, ids, CACHE_TTL_MINUTES, TimeUnit.MINUTES);
    }

    /**
     * 查询候选商品池：
     * - 偏好类目下的在售商品
     * - 按销量降序，取前 CANDIDATE_POOL_SIZE 个
     */
    private List<Product> getCandidates(List<Long> categoryIds, Long userId) {
        LambdaQueryWrapper<Product> wrapper = new LambdaQueryWrapper<>();
        wrapper.in(Product::getCategoryId, categoryIds)
                .eq(Product::getStatus, 1)
                .orderByDesc(Product::getSales)
                .last("LIMIT " + CANDIDATE_POOL_SIZE);
        return productMapper.selectList(wrapper);
    }

    /**
     * 排序 & 过滤：
     * - 排除用户已购买的商品
     * - 排序规则：销量 desc → 更新时间 desc（在 DB 查询中已按销量排序）
     * - 取 Top N
     */
    private List<Product> rankAndFilter(List<Product> candidates, Long userId, int limit) {
        // 获取用户已购买的商品ID集合
        Set<Long> purchasedIds = getPurchasedProductIds(userId);

        return candidates.stream()
                .filter(p -> !purchasedIds.contains(p.getId()))   // 排除已购买
                .sorted(Comparator
                        .comparing(Product::getSales, Comparator.nullsLast(Comparator.reverseOrder()))  // 销量 ↓
                        .thenComparing(Product::getUpdatedAt, Comparator.nullsLast(Comparator.reverseOrder()))) // 更新时间 ↓
                .limit(limit)
                .collect(Collectors.toList());
    }

    /**
     * 获取用户已购买的商品ID集合
     */
    private Set<Long> getPurchasedProductIds(Long userId) {
        LambdaQueryWrapper<UserBehavior> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(UserBehavior::getUserId, userId)
                .eq(UserBehavior::getBehaviorType, "BUY")
                .select(UserBehavior::getProductId);
        return userBehaviorService.list(wrapper).stream()
                .map(UserBehavior::getProductId)
                .collect(Collectors.toSet());
    }

    /**
     * 冷启动兜底：返回热销商品 Top N
     */
    private List<Product> getHotProducts(int limit) {
        LambdaQueryWrapper<Product> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Product::getStatus, 1)
                .orderByDesc(Product::getSales)
                .last("LIMIT " + limit);
        return productMapper.selectList(wrapper);
    }
}
