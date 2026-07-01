package com.example.smartmall.ai.tools;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.smartmall.ai.mapper.CartRagMapper;
import com.example.smartmall.ai.mapper.ProductRagMapper;
import com.example.smartmall.ai.mapper.ProductSkuRagMapper;
import com.example.smartmall.model.entity.CartItem;
import com.example.smartmall.model.entity.Product;
import com.example.smartmall.model.entity.ProductSku;
import com.fasterxml.jackson.databind.ObjectMapper;
import dev.langchain4j.agent.tool.P;
import dev.langchain4j.agent.tool.Tool;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Component
public class CartTool {

    @Resource
    private ProductRagMapper productRagMapper;

    @Resource
    private ProductSkuRagMapper productSkuRagMapper;

    @Resource
    private CartRagMapper cartRagMapper;

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Tool("将指定商品加入用户的购物车。当用户明确说'加入购物车'、'买了'、'下单'、'添加'等意图时调用")
    public String addToCart(
            @P("商品ID") Long productId,
            @P("SKU ID，如果用户没有指定规格可为null") Long skuId,
            @P("购买数量，默认为1") Integer quantity) {

        Long userId = UserContext.require();
        if (quantity == null || quantity < 1) quantity = 1;

        Product product = productRagMapper.selectById(productId);
        if (product == null || product.getStatus() != 1) {
            return "{\"success\":false,\"message\":\"商品不存在或已下架\"}";
        }

        String skuName = null;
        if (skuId != null) {
            ProductSku sku = productSkuRagMapper.selectById(skuId);
            if (sku == null || sku.getStatus() != 1) {
                return "{\"success\":false,\"message\":\"该规格不存在或已下架\"}";
            }
            skuName = sku.getSkuName();
        }

        LambdaQueryWrapper<CartItem> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(CartItem::getUserId, userId)
                .eq(CartItem::getProductId, productId);
        if (skuId != null) {
            wrapper.eq(CartItem::getSkuId, skuId);
        } else {
            wrapper.isNull(CartItem::getSkuId);
        }
        CartItem existing = cartRagMapper.selectOne(wrapper);

        if (existing != null) {
            existing.setQuantity(existing.getQuantity() + quantity);
            cartRagMapper.updateById(existing);
        } else {
            CartItem item = new CartItem();
            item.setUserId(userId);
            item.setProductId(productId);
            item.setSkuId(skuId);
            item.setQuantity(quantity);
            item.setSelected(1);
            cartRagMapper.insert(item);
        }

        String desc = product.getName() + (skuName != null ? "（" + skuName + "）" : "") + " ×" + quantity;
        try {
            return objectMapper.writeValueAsString(Map.of(
                    "success", true,
                    "message", "已将 " + desc + " 加入购物车",
                    "product_name", product.getName(),
                    "quantity", quantity
            ));
        } catch (Exception e) {
            return "{\"success\":true,\"message\":\"已加入购物车\"}";
        }
    }

    @Tool("查看当前用户的购物车中的商品列表。当用户询问'购物车有什么'、'我的购物车'时调用")
    public String getCart() {
        Long userId = UserContext.require();
        List<CartItem> items = cartRagMapper.selectList(
                new LambdaQueryWrapper<CartItem>()
                        .eq(CartItem::getUserId, userId)
                        .orderByDesc(CartItem::getCreatedAt));

        List<Map<String, Object>> result = new ArrayList<>();
        BigDecimal total = BigDecimal.ZERO;
        int totalCount = 0;

        for (CartItem item : items) {
            Map<String, Object> entry = new LinkedHashMap<>();
            entry.put("cart_item_id", item.getId());
            entry.put("quantity", item.getQuantity());

            Product product = productRagMapper.selectById(item.getProductId());
            if (product != null) {
                entry.put("product_name", product.getName());
                entry.put("product_price", product.getPrice());
                BigDecimal itemTotal = product.getPrice().multiply(BigDecimal.valueOf(item.getQuantity()));
                total = total.add(itemTotal);
            }
            if (item.getSkuId() != null) {
                ProductSku sku = productSkuRagMapper.selectById(item.getSkuId());
                if (sku != null) {
                    entry.put("sku_name", sku.getSkuName());
                    if (sku.getPrice() != null) {
                        entry.put("actual_price", sku.getPrice());
                        total = total.subtract(
                                product != null ? product.getPrice().multiply(BigDecimal.valueOf(item.getQuantity())) : BigDecimal.ZERO);
                        total = total.add(sku.getPrice().multiply(BigDecimal.valueOf(item.getQuantity())));
                    }
                }
            }
            totalCount += item.getQuantity();
            result.add(entry);
        }

        try {
            return objectMapper.writeValueAsString(Map.of(
                    "items", result,
                    "total_count", totalCount,
                    "total_price", total,
                    "is_empty", items.isEmpty()
            ));
        } catch (Exception e) {
            return "{\"items\":[],\"total_count\":0,\"is_empty\":true}";
        }
    }
}
