package com.example.smartmall.ai.tools;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.smartmall.ai.mapper.MallOrderRagMapper;
import com.example.smartmall.ai.mapper.OrderItemRagMapper;
import com.example.smartmall.ai.mapper.PaymentRagMapper;
import com.example.smartmall.ai.mapper.ProductRagMapper;
import com.example.smartmall.ai.mapper.ProductSkuRagMapper;
import com.example.smartmall.model.entity.MallOrder;
import com.example.smartmall.model.entity.OrderItem;
import com.example.smartmall.model.entity.PaymentRecord;
import com.example.smartmall.model.entity.Product;
import com.example.smartmall.model.entity.ProductSku;
import com.example.smartmall.ai.tools.UserContext;
import com.fasterxml.jackson.databind.ObjectMapper;
import dev.langchain4j.agent.tool.P;
import dev.langchain4j.agent.tool.Tool;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@Component
public class PaymentTool {

    @Resource
    private MallOrderRagMapper mallOrderRagMapper;

    @Resource
    private OrderItemRagMapper orderItemRagMapper;

    @Resource
    private PaymentRagMapper paymentRagMapper;

    @Resource
    private ProductRagMapper productRagMapper;

    @Resource
    private ProductSkuRagMapper productSkuRagMapper;

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Tool("对待付款订单执行付款操作。当用户说'付款'、'支付'、'去付款'时调用。需要用户指定订单ID或订单号")
    public String payOrder(
            @P("要付款的订单ID") Long orderId) {

        Long userId = UserContext.require();

        if (orderId == null) {
            return "{\"success\":false,\"message\":\"请指定要付款的订单ID\"}";
        }

        MallOrder order = mallOrderRagMapper.selectById(orderId);
        if (order == null || !order.getUserId().equals(userId)) {
            return "{\"success\":false,\"message\":\"订单不存在\"}";
        }
        if (!"PENDING_PAYMENT".equals(order.getStatus())) {
            return "{\"success\":false,\"message\":\"订单状态为" + order.getStatus() + "，无需付款\"}";
        }

        List<PaymentRecord> records = paymentRagMapper.selectList(
                new LambdaQueryWrapper<PaymentRecord>()
                        .eq(PaymentRecord::getOrderId, orderId)
                        .eq(PaymentRecord::getStatus, "UNPAID"));
        if (records.isEmpty()) {
            return "{\"success\":false,\"message\":\"未找到待支付的支付记录\"}";
        }
        PaymentRecord record = records.get(0);

        record.setStatus("PAID");
        record.setTradeNo("TRD" + System.currentTimeMillis());
        record.setPaidAt(LocalDateTime.now());
        paymentRagMapper.updateById(record);

        order.setStatus("PAID");
        mallOrderRagMapper.updateById(order);

        List<OrderItem> items = orderItemRagMapper.selectList(
                new LambdaQueryWrapper<OrderItem>()
                        .eq(OrderItem::getOrderId, orderId));
        for (OrderItem oi : items) {
            Product product = productRagMapper.selectById(oi.getProductId());
            if (product != null) {
                int newStock = Math.max(0, product.getStock() - oi.getQuantity());
                product.setStock(newStock);
                product.setSales((product.getSales() != null ? product.getSales() : 0) + oi.getQuantity());
                productRagMapper.updateById(product);
            }
            if (oi.getSkuId() != null) {
                ProductSku sku = productSkuRagMapper.selectById(oi.getSkuId());
                if (sku != null) {
                    int newSkuStock = Math.max(0, sku.getStock() - oi.getQuantity());
                    sku.setStock(newSkuStock);
                    productSkuRagMapper.updateById(sku);
                }
            }
        }

        try {
            return objectMapper.writeValueAsString(Map.of(
                    "success", true,
                    "order_no", order.getOrderNo(),
                    "amount", record.getAmount(),
                    "trade_no", record.getTradeNo(),
                    "message", "付款成功！订单 " + order.getOrderNo() + " 已支付 ¥" + record.getAmount()
            ));
        } catch (Exception e) {
            return "{\"success\":true,\"message\":\"付款成功\"}";
        }
    }
}
