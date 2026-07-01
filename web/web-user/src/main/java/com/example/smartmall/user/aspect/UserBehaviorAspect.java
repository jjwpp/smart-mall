package com.example.smartmall.user.aspect;

import com.example.smartmall.model.entity.CartItem;
import com.example.smartmall.model.entity.MallOrder;
import com.example.smartmall.model.entity.OrderItem;
import com.example.smartmall.user.mapper.OrderItemMapper;
import com.example.smartmall.user.service.ProductService;
import com.example.smartmall.user.service.UserBehaviorService;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import jakarta.annotation.Resource;
import org.aspectj.lang.JoinPoint;
import org.aspectj.lang.annotation.AfterReturning;
import org.aspectj.lang.annotation.Aspect;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.Map;

/**
 * 用户行为埋点切面
 *
 * 通过 AOP 在原有业务接口执行成功后自动记录用户行为，
 * 完全不侵入原有 Controller/Service 代码。
 */
@Aspect
@Component
public class UserBehaviorAspect {

    private static final Logger log = LoggerFactory.getLogger(UserBehaviorAspect.class);

    @Resource
    private UserBehaviorService userBehaviorService;

    @Resource
    private ProductService productService;

    @Resource
    private OrderItemMapper orderItemMapper;

    // ==================== 浏览商品 ====================

    /**
     * 浏览商品详情：拦截 ProductController.getById()
     * 注意：浏览行为无法从 URL 路径获取 userId（当前项目未做全局登录拦截），
     * 此处记录 productId 便于后续扩展。若后续接入登录态，可从 token 中提取 userId。
     */
    @AfterReturning(pointcut = "execution(* com.example.smartmall.user.controller.ProductController.getById(..)) && args(productId)")
    public void afterViewProduct(JoinPoint joinPoint, Long productId) {
        // 浏览行为暂不关联用户（当前接口无 userId 参数）
        // 留作扩展点：可从 JWT token 或 ThreadLocal 中获取当前登录用户
    }

    // ==================== 收藏商品 ====================

    /**
     * 收藏商品：拦截 FavoriteController.toggle()
     */
    @AfterReturning(
        pointcut = "execution(* com.example.smartmall.user.controller.FavoriteController.toggle(..)) && args(productId, userId)",
        returning = "result"
    )
    public void afterFavorite(JoinPoint joinPoint, Long productId, Long userId, Object result) {
        try {
            // 无论收藏还是取消收藏都记录（反映用户兴趣）
            recordBehavior(userId, productId, "FAVORITE");
        } catch (Exception e) {
            log.warn("收藏埋点失败 userId={} productId={}: {}", userId, productId, e.getMessage());
        }
    }

    // ==================== 加入购物车 ====================

    /**
     * 加入购物车：拦截 CartItemController.add()
     */
    @AfterReturning(pointcut = "execution(* com.example.smartmall.user.controller.CartItemController.add(..)) && args(cartItem)", argNames = "cartItem")
    public void afterAddCart(CartItem cartItem) {
        try {
            if (cartItem != null && cartItem.getUserId() != null && cartItem.getProductId() != null) {
                recordBehavior(cartItem.getUserId(), cartItem.getProductId(), "CART");
            }
        } catch (Exception e) {
            log.warn("加购埋点失败: {}", e.getMessage());
        }
    }

    // ==================== 下单成功 ====================

    /**
     * 下单成功：拦截 MallOrderServiceImpl.checkout()
     * checkout 返回的 MallOrder 包含了完整的订单信息，
     * 通过 OrderItemMapper 查询订单中的所有商品并逐一记录 BUY 行为。
     */
    @AfterReturning(
        pointcut = "execution(* com.example.smartmall.user.service.impl.MallOrderServiceImpl.checkout(..))",
        returning = "order"
    )
    public void afterCheckout(MallOrder order) {
        try {
            if (order == null || order.getUserId() == null || order.getId() == null) return;

            // 查询订单中的所有商品明细
            LambdaQueryWrapper<OrderItem> wrapper = new LambdaQueryWrapper<>();
            wrapper.eq(OrderItem::getOrderId, order.getId());
            var orderItems = orderItemMapper.selectList(wrapper);

            if (orderItems != null) {
                for (OrderItem item : orderItems) {
                    recordBehavior(order.getUserId(), item.getProductId(), "BUY");
                }
                log.debug("订单购买埋点完成: userId={} orderId={} items={}",
                        order.getUserId(), order.getId(), orderItems.size());
            }
        } catch (Exception e) {
            log.warn("下单埋点失败: {}", e.getMessage());
        }
    }

    // ==================== 内部工具方法 ====================

    /**
     * 记录行为：查询商品类目 → 写入 MySQL + 更新 Redis 偏好分数
     */
    private void recordBehavior(Long userId, Long productId, String behaviorType) {
        if (userId == null || productId == null) return;

        var product = productService.getById(productId);
        if (product == null) {
            log.warn("商品不存在，跳过埋点: productId={}", productId);
            return;
        }

        userBehaviorService.record(userId, productId, product.getCategoryId(), behaviorType);
    }
}
