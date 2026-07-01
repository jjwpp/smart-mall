package com.example.smartmall.ai.tools;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.smartmall.ai.mapper.*;
import com.example.smartmall.model.entity.*;
import com.example.smartmall.ai.tools.UserContext;
import com.fasterxml.jackson.databind.ObjectMapper;
import dev.langchain4j.agent.tool.P;
import dev.langchain4j.agent.tool.Tool;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.*;

@Component
public class OrderTool {

    @Resource
    private CartRagMapper cartRagMapper;

    @Resource
    private ProductRagMapper productRagMapper;

    @Resource
    private ProductSkuRagMapper productSkuRagMapper;

    @Resource
    private MallOrderRagMapper mallOrderRagMapper;

    @Resource
    private OrderItemRagMapper orderItemRagMapper;

    @Resource
    private UserAddressRagMapper userAddressRagMapper;

    @Resource
    private PaymentRagMapper paymentRagMapper;

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Tool("将购物车中的商品结算生成订单。当用户说'去结算'、'结账'、'下单'、'帮我生成订单'、'购买购物车里的东西'时调用。调用前应先通过 get_cart 确认购物车不为空")
    public String checkout(
            @P("收货地址ID。如用户未指定，可为null，系统将使用默认地址") Long addressId) {

        Long userId = UserContext.require();

        List<CartItem> cartItems = cartRagMapper.selectList(
                new LambdaQueryWrapper<CartItem>()
                        .eq(CartItem::getUserId, userId));
        if (cartItems.isEmpty()) {
            return "{\"success\":false,\"message\":\"购物车是空的，请先加入商品再结算\"}";
        }

        UserAddress address;
        if (addressId != null) {
            address = userAddressRagMapper.selectById(addressId);
            if (address == null || !address.getUserId().equals(userId)) {
                return "{\"success\":false,\"message\":\"收货地址不存在，请检查地址信息\"}";
            }
        } else {
            List<UserAddress> addresses = userAddressRagMapper.selectList(
                    new LambdaQueryWrapper<UserAddress>()
                            .eq(UserAddress::getUserId, userId)
                            .eq(UserAddress::getIsDefault, 1));
            if (addresses.isEmpty()) {
                addresses = userAddressRagMapper.selectList(
                        new LambdaQueryWrapper<UserAddress>()
                                .eq(UserAddress::getUserId, userId));
            }
            if (addresses.isEmpty()) {
                return "{\"success\":false,\"message\":\"没有收货地址，请先在「收货地址」页面添加地址后再结算\"}";
            }
            address = addresses.get(0);
        }

        List<OrderItem> orderItems = new ArrayList<>();
        BigDecimal totalAmount = BigDecimal.ZERO;

        for (CartItem ci : cartItems) {
            Product product = productRagMapper.selectById(ci.getProductId());
            if (product == null || product.getStatus() != 1) continue;

            OrderItem oi = new OrderItem();
            oi.setProductId(ci.getProductId());
            oi.setProductName(product.getName());
            oi.setQuantity(ci.getQuantity() != null ? ci.getQuantity() : 1);

            BigDecimal price = product.getPrice();
            if (ci.getSkuId() != null) {
                oi.setSkuId(ci.getSkuId());
                ProductSku sku = productSkuRagMapper.selectById(ci.getSkuId());
                if (sku != null) {
                    oi.setSkuName(sku.getSkuName());
                    if (sku.getPrice() != null) price = sku.getPrice();
                }
            }
            oi.setProductPrice(price);
            totalAmount = totalAmount.add(price.multiply(BigDecimal.valueOf(oi.getQuantity())));
            orderItems.add(oi);
        }

        if (orderItems.isEmpty()) {
            return "{\"success\":false,\"message\":\"购物车中没有有效商品，请检查商品状态\"}";
        }

        String orderNo = "AI" + System.currentTimeMillis() +
                String.format("%04d", new Random().nextInt(10000));

        MallOrder order = new MallOrder();
        order.setOrderNo(orderNo);
        order.setUserId(userId);
        order.setAddressId(address.getId());
        order.setTotalAmount(totalAmount);
        order.setPayAmount(totalAmount);
        order.setStatus("PENDING_PAYMENT");
        mallOrderRagMapper.insert(order);

        for (OrderItem oi : orderItems) {
            oi.setOrderId(order.getId());
            orderItemRagMapper.insert(oi);
        }

        // 创建支付记录（与 web-user MallOrderServiceImpl 一致）
        PaymentRecord paymentRecord = new PaymentRecord();
        paymentRecord.setOrderId(order.getId());
        paymentRecord.setPaymentNo("PAY" + System.currentTimeMillis());
        paymentRecord.setChannel("ALIPAY_SANDBOX");
        paymentRecord.setAmount(totalAmount);
        paymentRecord.setStatus("UNPAID");
        paymentRagMapper.insert(paymentRecord);

        cartRagMapper.delete(new LambdaQueryWrapper<CartItem>().eq(CartItem::getUserId, userId));

        StringBuilder itemsDesc = new StringBuilder();
        for (OrderItem oi : orderItems) {
            itemsDesc.append(oi.getProductName())
                    .append(oi.getSkuName() != null ? "（" + oi.getSkuName() + "）" : "")
                    .append(" ×").append(oi.getQuantity())
                    .append(" ¥").append(oi.getProductPrice())
                    .append("; ");
        }

        try {
            return objectMapper.writeValueAsString(Map.of(
                    "success", true,
                    "order_no", orderNo,
                    "order_id", order.getId(),
                    "total_amount", totalAmount,
                    "item_count", orderItems.size(),
                    "address", address.getProvince() + address.getCity() + address.getDistrict() + address.getDetail(),
                    "receiver", address.getReceiverName(),
                    "status", "PENDING_PAYMENT",
                    "items", itemsDesc.toString(),
                    "message", "订单已生成，共 " + orderItems.size() + " 件商品，合计 ¥" + totalAmount + "，请尽快付款"
            ));
        } catch (Exception e) {
            return "{\"success\":true,\"order_no\":\"" + orderNo + "\",\"message\":\"订单已生成\"}";
        }
    }

    @Tool("查看当前用户的订单列表。当用户询问'我的订单'、'订单状态'、'买了什么'时调用")
    public String getMyOrders(
            @P("订单状态筛选：PENDING_PAYMENT/PAID/SHIPPED/COMPLETED/CANCELLED，不传则查全部") String status) {

        Long userId = UserContext.require();

        LambdaQueryWrapper<MallOrder> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(MallOrder::getUserId, userId);
        if (status != null && !status.isEmpty()) {
            wrapper.eq(MallOrder::getStatus, status);
        }
        wrapper.orderByDesc(MallOrder::getCreatedAt);
        wrapper.last("LIMIT 10");
        List<MallOrder> orders = mallOrderRagMapper.selectList(wrapper);

        List<Map<String, Object>> result = new ArrayList<>();
        for (MallOrder o : orders) {
            Map<String, Object> entry = new LinkedHashMap<>();
            entry.put("order_id", o.getId());
            entry.put("order_no", o.getOrderNo());
            entry.put("total_amount", o.getTotalAmount());
            entry.put("status", o.getStatus());
            entry.put("status_text", switch (o.getStatus()) {
                case "PENDING_PAYMENT" -> "待付款";
                case "PAID" -> "已付款";
                case "SHIPPED" -> "已发货";
                case "COMPLETED" -> "已完成";
                case "CANCELLED" -> "已取消";
                default -> o.getStatus();
            });
            entry.put("created_at", o.getCreatedAt() != null ? o.getCreatedAt().toString() : null);
            result.add(entry);
        }

        try {
            return objectMapper.writeValueAsString(Map.of(
                    "orders", result,
                    "count", result.size(),
                    "is_empty", orders.isEmpty()
            ));
        } catch (Exception e) {
            return "{\"orders\":[],\"count\":0,\"is_empty\":true}";
        }
    }
}
