package com.example.smartmall.ai.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.smartmall.ai.config.DeepSeekConfig;
import com.example.smartmall.ai.dto.ChatRequest;
import com.example.smartmall.ai.entity.AiMessage;
import com.example.smartmall.ai.entity.AiSession;
import com.example.smartmall.ai.mapper.*;
import com.example.smartmall.ai.service.AiMessageService;
import com.example.smartmall.ai.service.AiSessionService;
import com.example.smartmall.ai.service.AiService;
import com.example.smartmall.model.entity.*;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.annotation.Resource;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.concurrent.Executor;

@Service
public class AiServiceImpl implements AiService {

    private static final Logger log = LoggerFactory.getLogger(AiServiceImpl.class);

    /** 函数调用最大轮次，防止死循环 */
    private static final int MAX_TOOL_ROUNDS = 5;

    @Resource
    private DeepSeekConfig deepSeekConfig;

    @Resource
    private AiSessionService aiSessionService;

    @Resource
    private AiMessageService aiMessageService;

    @Resource
    private ProductRagMapper productRagMapper;

    @Resource
    private ProductSkuRagMapper productSkuRagMapper;

    @Resource
    private CategoryRagMapper categoryRagMapper;

    @Resource
    private CouponRagMapper couponRagMapper;

    @Resource
    private CartRagMapper cartRagMapper;

    @Resource
    private MallOrderRagMapper mallOrderRagMapper;

    @Resource
    private OrderItemRagMapper orderItemRagMapper;

    @Resource
    private UserAddressRagMapper userAddressRagMapper;

    @Resource
    private PaymentRagMapper paymentRagMapper;

    @Resource(name = "aiExecutor")
    private Executor aiExecutor;

    private final ObjectMapper objectMapper = new ObjectMapper();

    // ==================== 工具定义 ====================

    /**
     * AI 可调用的工具列表（OpenAI Function Calling 格式）
     */
    private List<Map<String, Object>> buildTools() {
        List<Map<String, Object>> tools = new ArrayList<>();

        // 工具1：搜索商品
        tools.add(Map.of(
                "type", "function",
                "function", Map.of(
                        "name", "search_products",
                        "description", "根据关键词搜索商城商品，返回匹配的商品名称、价格、库存、销量等信息。当用户询问商品信息、想找某类商品时调用。",
                        "parameters", Map.of(
                                "type", "object",
                                "properties", Map.of(
                                        "keyword", Map.of("type", "string", "description", "搜索关键词，如商品名称、品类名")
                                ),
                                "required", List.of("keyword")
                        )
                )
        ));

        // 工具2：加入购物车
        tools.add(Map.of(
                "type", "function",
                "function", Map.of(
                        "name", "add_to_cart",
                        "description", "将指定商品加入用户的购物车。当用户明确说'加入购物车'、'买了'、'下单'、'添加'等意图时调用。",
                        "parameters", Map.of(
                                "type", "object",
                                "properties", Map.of(
                                        "product_id", Map.of("type", "integer", "description", "商品ID"),
                                        "sku_id", Map.of("type", "integer", "description", "SKU ID，如果用户没有指定规格可为null"),
                                        "quantity", Map.of("type", "integer", "description", "购买数量，默认为1")
                                ),
                                "required", List.of("product_id")
                        )
                )
        ));

        // 工具3：查看购物车
        tools.add(Map.of(
                "type", "function",
                "function", Map.of(
                        "name", "get_cart",
                        "description", "查看当前用户的购物车中的商品列表。当用户询问'购物车有什么'、'我的购物车'时调用。",
                        "parameters", Map.of(
                                "type", "object",
                                "properties", Map.of(),
                                "required", List.of()
                        )
                )
        ));

        // 工具4：获取商品详情
        tools.add(Map.of(
                "type", "function",
                "function", Map.of(
                        "name", "get_product_detail",
                        "description", "获取指定商品的详细信息，包括SKU规格、描述等。当用户想了解某个具体商品的详情时调用。",
                        "parameters", Map.of(
                                "type", "object",
                                "properties", Map.of(
                                        "product_id", Map.of("type", "integer", "description", "商品ID")
                                ),
                                "required", List.of("product_id")
                        )
                )
        ));

        // 工具5：去结算 / 创建订单
        tools.add(Map.of(
                "type", "function",
                "function", Map.of(
                        "name", "checkout",
                        "description", "将购物车中的商品结算生成订单。当用户说'去结算'、'结账'、'下单'、'帮我生成订单'、'购买购物车里的东西'时调用。调用前应先通过 get_cart 确认购物车不为空。",
                        "parameters", Map.of(
                                "type", "object",
                                "properties", Map.of(
                                        "address_id", Map.of("type", "integer", "description", "收货地址ID。如用户未指定，可为null，系统将使用默认地址。")
                                ),
                                "required", List.of()
                        )
                )
        ));

        // 工具6：查看我的订单
        tools.add(Map.of(
                "type", "function",
                "function", Map.of(
                        "name", "get_my_orders",
                        "description", "查看当前用户的订单列表。当用户询问'我的订单'、'订单状态'、'买了什么'时调用。",
                        "parameters", Map.of(
                                "type", "object",
                                "properties", Map.of(
                                        "status", Map.of("type", "string", "description", "订单状态筛选：PENDING_PAYMENT/PAID/SHIPPED/COMPLETED/CANCELLED，不传则查全部")
                                ),
                                "required", List.of()
                        )
                )
        ));

        // 工具7：付款
        tools.add(Map.of(
                "type", "function",
                "function", Map.of(
                        "name", "pay_order",
                        "description", "对待付款订单执行付款操作。当用户说'付款'、'支付'、'去付款'时调用。需要用户指定订单ID或订单号。",
                        "parameters", Map.of(
                                "type", "object",
                                "properties", Map.of(
                                        "order_id", Map.of("type", "integer", "description", "要付款的订单ID")
                                ),
                                "required", List.of("order_id")
                        )
                )
        ));

        return tools;
    }

    // ==================== 主流程 ====================

    @Override
    public SseEmitter chatStream(ChatRequest request, Long userId) {
        SseEmitter emitter = new SseEmitter(5 * 60 * 1000L);
        aiExecutor.execute(() -> processChat(request, userId, emitter));
        return emitter;
    }

    private void processChat(ChatRequest request, Long userId, SseEmitter emitter) {
        try {
            // 1. 获取或创建会话
            AiSession session = getOrCreateSession(request.getSessionId(), userId, request.getMessage());

            // 2. 保存用户消息
            AiMessage userMsg = new AiMessage();
            userMsg.setSessionId(session.getId());
            userMsg.setRole("user");
            userMsg.setContent(request.getMessage());
            userMsg.setTokens(0);
            aiMessageService.save(userMsg);

            // 3. 构建消息列表
            List<Map<String, Object>> messages = buildMessages(session.getId(), request, userId);

            // 4. ★ 函数调用循环 + 最终流式输出
            String finalContent = functionCallingLoop(messages, emitter, userId);

            // 5. 保存 AI 最终回复
            if (finalContent != null && !finalContent.isEmpty()) {
                AiMessage assistantMsg = new AiMessage();
                assistantMsg.setSessionId(session.getId());
                assistantMsg.setRole("assistant");
                assistantMsg.setContent(finalContent);
                assistantMsg.setTokens(estimateTokens(finalContent));
                aiMessageService.save(assistantMsg);
            }

            // 6. 更新会话标题
            if ("新对话".equals(session.getTitle())) {
                String title = request.getMessage();
                if (title.length() > 20) title = title.substring(0, 20) + "...";
                session.setTitle(title);
                aiSessionService.updateById(session);
            }

            // 7. 发送完成事件
            Map<String, Object> doneData = new LinkedHashMap<>();
            doneData.put("sessionId", session.getId());
            emitter.send(SseEmitter.event().name("done").data(doneData));
            emitter.complete();

        } catch (Exception e) {
            log.error("AI chat error", e);
            safeEmit(emitter, "error", "AI 服务异常: " + e.getMessage());
            emitter.completeWithError(e);
        }
    }

    // ==================== 函数调用循环 ====================

    /**
     * 函数调用循环：反复调用 DeepSeek，直到不再需要调用工具，最后流式输出回复
     *
     * @return AI 最终的文本回复
     */
    private String functionCallingLoop(List<Map<String, Object>> messages, SseEmitter emitter, Long userId) throws Exception {
        for (int round = 0; round < MAX_TOOL_ROUNDS; round++) {
            // 发送非流式请求（带工具定义）
            Map<String, Object> respBody = callDeepSeekNonStream(messages, true);

            List<Map<String, Object>> choices = (List<Map<String, Object>>) respBody.get("choices");
            if (choices == null || choices.isEmpty()) break;

            Map<String, Object> choice = choices.get(0);
            Map<String, Object> message = (Map<String, Object>) choice.get("message");

            // 检查是否有 tool_calls
            List<Map<String, Object>> toolCalls = (List<Map<String, Object>>) message.get("tool_calls");
            if (toolCalls != null && !toolCalls.isEmpty()) {
                // ★ 有工具调用：执行工具，把结果加入消息，继续循环
                log.info("Round {}: AI requested {} tool call(s)", round + 1, toolCalls.size());

                // 把 AI 的消息（含 tool_calls）加入历史
                messages.add(message);

                // 逐个执行工具
                for (Map<String, Object> tc : toolCalls) {
                    String toolCallId = (String) tc.get("id");
                    Map<String, Object> function = (Map<String, Object>) tc.get("function");
                    String funcName = (String) function.get("name");
                    String funcArgs = (String) function.get("arguments");

                    // 通知前端正在执行操作
                    String statusMsg = getToolStatusMessage(funcName, funcArgs);
                    safeEmit(emitter, "status", statusMsg);

                    // 执行工具
                    String toolResult = executeTool(funcName, funcArgs, userId);

                    // 把工具结果加入消息
                    Map<String, Object> toolMsg = new LinkedHashMap<>();
                    toolMsg.put("role", "tool");
                    toolMsg.put("tool_call_id", toolCallId);
                    toolMsg.put("content", toolResult);
                    messages.add(toolMsg);

                    log.info("Tool {} result: {}", funcName,
                            toolResult.length() > 200 ? toolResult.substring(0, 200) + "..." : toolResult);
                }
                // 继续下一轮循环
                continue;
            }

            // ★ 没有 tool_calls：这是最终文本回复
            String content = (String) message.get("content");
            if (content != null && !content.isEmpty()) {
                // 流式输出最终回复（重新发送流式请求）
                return streamFinalResponse(messages, emitter);
            }
            break;
        }

        // 兜底：超过最大轮次
        return streamFinalResponse(messages, emitter);
    }

    /**
     * 调用 DeepSeek 非流式接口
     */
    private Map<String, Object> callDeepSeekNonStream(List<Map<String, Object>> messages, boolean withTools) throws Exception {
        Map<String, Object> requestBody = new LinkedHashMap<>();
        requestBody.put("model", deepSeekConfig.getModel());
        requestBody.put("messages", messages);
        requestBody.put("stream", false);
        requestBody.put("max_tokens", deepSeekConfig.getMaxTokens());
        requestBody.put("temperature", deepSeekConfig.getTemperature());
        if (withTools) {
            requestBody.put("tools", buildTools());
            requestBody.put("tool_choice", "auto");
        }

        String requestJson = objectMapper.writeValueAsString(requestBody);
        log.debug("DeepSeek non-stream request ({} chars)", requestJson.length());

        RestTemplate rt = createRestTemplate();
        String url = deepSeekConfig.getBaseUrl() + "/v1/chat/completions";

        String responseJson = rt.execute(url, HttpMethod.POST, req -> {
            req.getHeaders().setContentType(MediaType.APPLICATION_JSON);
            req.getHeaders().setBearerAuth(deepSeekConfig.getApiKey());
            try (OutputStream os = req.getBody()) {
                os.write(requestJson.getBytes(StandardCharsets.UTF_8));
                os.flush();
            }
        }, res -> {
            try (BufferedReader reader = new BufferedReader(
                    new InputStreamReader(res.getBody(), StandardCharsets.UTF_8))) {
                StringBuilder sb = new StringBuilder();
                String line;
                while ((line = reader.readLine()) != null) sb.append(line);
                return sb.toString();
            }
        });

        return objectMapper.readValue(responseJson, new TypeReference<Map<String, Object>>() {});
    }

    /**
     * 流式输出最终回复并返回完整文本
     */
    private String streamFinalResponse(List<Map<String, Object>> messages, SseEmitter emitter) throws Exception {
        Map<String, Object> requestBody = new LinkedHashMap<>();
        requestBody.put("model", deepSeekConfig.getModel());
        requestBody.put("messages", messages);
        requestBody.put("stream", true);
        requestBody.put("max_tokens", deepSeekConfig.getMaxTokens());
        requestBody.put("temperature", deepSeekConfig.getTemperature());

        String requestJson = objectMapper.writeValueAsString(requestBody);

        RestTemplate rt = createStreamingRestTemplate();
        String url = deepSeekConfig.getBaseUrl() + "/v1/chat/completions";

        StringBuilder fullResponse = new StringBuilder();

        rt.execute(url, HttpMethod.POST, req -> {
            req.getHeaders().setContentType(MediaType.APPLICATION_JSON);
            req.getHeaders().setBearerAuth(deepSeekConfig.getApiKey());
            req.getHeaders().setAccept(Collections.singletonList(MediaType.TEXT_EVENT_STREAM));
            try (OutputStream os = req.getBody()) {
                os.write(requestJson.getBytes(StandardCharsets.UTF_8));
                os.flush();
            }
        }, res -> {
            try (BufferedReader reader = new BufferedReader(
                    new InputStreamReader(res.getBody(), StandardCharsets.UTF_8))) {
                String line;
                while ((line = reader.readLine()) != null) {
                    if (line.isEmpty()) continue;
                    if (line.startsWith("data: ")) {
                        String data = line.substring(6).trim();
                        if ("[DONE]".equals(data)) break;
                        try {
                            Map<String, Object> chunk = objectMapper.readValue(data,
                                    new TypeReference<Map<String, Object>>() {});
                            List<Map<String, Object>> choices =
                                    (List<Map<String, Object>>) chunk.get("choices");
                            if (choices != null && !choices.isEmpty()) {
                                Map<String, Object> delta =
                                        (Map<String, Object>) choices.get(0).get("delta");
                                if (delta != null) {
                                    String content = (String) delta.get("content");
                                    if (content != null && !content.isEmpty()) {
                                        fullResponse.append(content);
                                        Map<String, String> eventData = new LinkedHashMap<>();
                                        eventData.put("content", content);
                                        emitter.send(SseEmitter.event()
                                                .name("message").data(eventData));
                                    }
                                }
                            }
                        } catch (Exception e) {
                            log.warn("Parse SSE chunk failed: {}", data, e);
                        }
                    }
                }
            }
            return null;
        });

        return fullResponse.toString();
    }

    // ==================== 工具执行 ====================

    /**
     * 执行工具调用，返回 JSON 字符串结果
     */
    private String executeTool(String funcName, String funcArgs, Long userId) {
        try {
            Map<String, Object> args = objectMapper.readValue(funcArgs,
                    new TypeReference<Map<String, Object>>() {});
            return switch (funcName) {
                case "search_products" -> searchProducts((String) args.get("keyword"));
                case "add_to_cart" -> addToCart(args, userId);
                case "get_cart" -> getCart(userId);
                case "get_product_detail" -> getProductDetail(args);
                case "checkout" -> checkout(args, userId);
                case "get_my_orders" -> getMyOrders(args, userId);
                case "pay_order" -> payOrder(args, userId);
                default -> "{\"error\":\"未知工具: " + funcName + "\"}";
            };
        } catch (Exception e) {
            log.error("Execute tool {} failed", funcName, e);
            return "{\"error\":\"执行失败: " + e.getMessage() + "\"}";
        }
    }

    /**
     * 工具：搜索商品
     */
    private String searchProducts(String keyword) {
        List<Product> products = productRagMapper.selectList(
                new LambdaQueryWrapper<Product>()
                        .eq(Product::getStatus, 1)
                        .like(Product::getName, keyword)
                        .orderByDesc(Product::getSales)
                        .last("LIMIT 10"));

        if (products.isEmpty()) {
            // 没找到精确匹配，尝试模糊搜索
            products = productRagMapper.selectList(
                    new LambdaQueryWrapper<Product>()
                            .eq(Product::getStatus, 1)
                            .last("LIMIT 10"));
            // 在内存中简单匹配
            products = products.stream()
                    .filter(p -> p.getName() != null && p.getName().contains(keyword))
                    .limit(5)
                    .toList();
        }

        List<Map<String, Object>> result = new ArrayList<>();
        for (Product p : products) {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("product_id", p.getId());
            item.put("name", p.getName());
            item.put("subtitle", p.getSubtitle());
            item.put("price", p.getPrice());
            item.put("stock", p.getStock());
            item.put("sales", p.getSales());
            // 查询SKU
            List<ProductSku> skus = productSkuRagMapper.selectList(
                    new LambdaQueryWrapper<ProductSku>()
                            .eq(ProductSku::getProductId, p.getId())
                            .eq(ProductSku::getStatus, 1));
            if (!skus.isEmpty()) {
                List<Map<String, Object>> skuList = new ArrayList<>();
                for (ProductSku sku : skus) {
                    Map<String, Object> s = new LinkedHashMap<>();
                    s.put("sku_id", sku.getId());
                    s.put("sku_name", sku.getSkuName());
                    s.put("price", sku.getPrice());
                    s.put("stock", sku.getStock());
                    s.put("specs", sku.getSpecs());
                    skuList.add(s);
                }
                item.put("skus", skuList);
            }
            result.add(item);
        }

        try {
            return objectMapper.writeValueAsString(Map.of("products", result, "count", result.size()));
        } catch (Exception e) {
            return "{\"products\":[],\"count\":0}";
        }
    }

    /**
     * 工具：加入购物车
     */
    private String addToCart(Map<String, Object> args, Long userId) {
        Long productId = toLong(args.get("product_id"));
        Long skuId = toLong(args.get("sku_id"));
        Integer quantity = args.get("quantity") != null ? ((Number) args.get("quantity")).intValue() : 1;
        if (quantity < 1) quantity = 1;

        // 验证商品存在且上架
        Product product = productRagMapper.selectById(productId);
        if (product == null || product.getStatus() != 1) {
            return "{\"success\":false,\"message\":\"商品不存在或已下架\"}";
        }

        // 如果指定了SKU，验证SKU存在
        String skuName = null;
        if (skuId != null) {
            ProductSku sku = productSkuRagMapper.selectById(skuId);
            if (sku == null || sku.getStatus() != 1) {
                return "{\"success\":false,\"message\":\"该规格不存在或已下架\"}";
            }
            skuName = sku.getSkuName();
        }

        // 检查购物车是否已存在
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

    /**
     * 工具：查看购物车
     */
    private String getCart(Long userId) {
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

    /**
     * 工具：获取商品详情
     */
    private String getProductDetail(Map<String, Object> args) {
        Long productId = toLong(args.get("product_id"));
        Product product = productRagMapper.selectById(productId);
        if (product == null) {
            return "{\"error\":\"商品不存在\"}";
        }
        List<ProductSku> skus = productSkuRagMapper.selectList(
                new LambdaQueryWrapper<ProductSku>()
                        .eq(ProductSku::getProductId, productId)
                        .eq(ProductSku::getStatus, 1));

        Map<String, Object> detail = new LinkedHashMap<>();
        detail.put("product_id", product.getId());
        detail.put("name", product.getName());
        detail.put("subtitle", product.getSubtitle());
        detail.put("description", product.getDescription());
        detail.put("price", product.getPrice());
        detail.put("stock", product.getStock());
        detail.put("sales", product.getSales());

        if (!skus.isEmpty()) {
            List<Map<String, Object>> skuList = new ArrayList<>();
            for (ProductSku sku : skus) {
                skuList.add(Map.of(
                        "sku_id", sku.getId(),
                        "sku_name", sku.getSkuName(),
                        "price", sku.getPrice(),
                        "stock", sku.getStock(),
                        "specs", sku.getSpecs() != null ? sku.getSpecs() : "{}"
                ));
            }
            detail.put("skus", skuList);
        }
        try {
            return objectMapper.writeValueAsString(detail);
        } catch (Exception e) {
            return "{\"error\":\"序列化失败\"}";
        }
    }

    /**
     * 工具：去结算 — 将购物车商品生成订单
     */
    private String checkout(Map<String, Object> args, Long userId) {
        // 1. 获取购物车中选中的商品
        List<CartItem> cartItems = cartRagMapper.selectList(
                new LambdaQueryWrapper<CartItem>()
                        .eq(CartItem::getUserId, userId));
        if (cartItems.isEmpty()) {
            return "{\"success\":false,\"message\":\"购物车是空的，请先加入商品再结算\"}";
        }

        // 2. 获取收货地址
        Long addressId = toLong(args.get("address_id"));
        UserAddress address;
        if (addressId != null) {
            address = userAddressRagMapper.selectById(addressId);
            if (address == null || !address.getUserId().equals(userId)) {
                return "{\"success\":false,\"message\":\"收货地址不存在，请检查地址信息\"}";
            }
        } else {
            // 使用默认地址
            List<UserAddress> addresses = userAddressRagMapper.selectList(
                    new LambdaQueryWrapper<UserAddress>()
                            .eq(UserAddress::getUserId, userId)
                            .eq(UserAddress::getIsDefault, 1));
            if (addresses.isEmpty()) {
                // 没有默认地址，取第一个
                addresses = userAddressRagMapper.selectList(
                        new LambdaQueryWrapper<UserAddress>()
                                .eq(UserAddress::getUserId, userId));
            }
            if (addresses.isEmpty()) {
                return "{\"success\":false,\"message\":\"没有收货地址，请先在「收货地址」页面添加地址后再结算\"}";
            }
            address = addresses.get(0);
        }

        // 3. 计算金额并构建订单明细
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

        // 4. 生成订单号
        String orderNo = "AI" + System.currentTimeMillis() +
                String.format("%04d", new Random().nextInt(10000));

        // 5. 创建订单
        MallOrder order = new MallOrder();
        order.setOrderNo(orderNo);
        order.setUserId(userId);
        order.setAddressId(address.getId());
        order.setTotalAmount(totalAmount);
        order.setPayAmount(totalAmount);
        order.setStatus("PENDING_PAYMENT");
        mallOrderRagMapper.insert(order);

        // 6. 保存订单明细
        for (OrderItem oi : orderItems) {
            oi.setOrderId(order.getId());
            orderItemRagMapper.insert(oi);
        }

        // 7. 清空购物车
        cartRagMapper.delete(new LambdaQueryWrapper<CartItem>().eq(CartItem::getUserId, userId));

        // 8. 构建返回信息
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

    /**
     * 工具：查看我的订单
     */
    private String getMyOrders(Map<String, Object> args, Long userId) {
        LambdaQueryWrapper<MallOrder> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(MallOrder::getUserId, userId);
        String status = (String) args.get("status");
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

    /**
     * 工具：付款
     */
    private String payOrder(Map<String, Object> args, Long userId) {
        Long orderId = toLong(args.get("order_id"));
        if (orderId == null) {
            return "{\"success\":false,\"message\":\"请指定要付款的订单ID\"}";
        }

        // 查订单
        MallOrder order = mallOrderRagMapper.selectById(orderId);
        if (order == null || !order.getUserId().equals(userId)) {
            return "{\"success\":false,\"message\":\"订单不存在\"}";
        }
        if (!"PENDING_PAYMENT".equals(order.getStatus())) {
            return "{\"success\":false,\"message\":\"订单状态为" + order.getStatus() + "，无需付款\"}";
        }

        // 查支付记录
        List<PaymentRecord> records = paymentRagMapper.selectList(
                new LambdaQueryWrapper<PaymentRecord>()
                        .eq(PaymentRecord::getOrderId, orderId)
                        .eq(PaymentRecord::getStatus, "UNPAID"));
        if (records.isEmpty()) {
            return "{\"success\":false,\"message\":\"未找到待支付的支付记录\"}";
        }
        PaymentRecord record = records.get(0);

        // 模拟付款：更新支付记录
        record.setStatus("PAID");
        record.setTradeNo("TRD" + System.currentTimeMillis());
        record.setPaidAt(java.time.LocalDateTime.now());
        paymentRagMapper.updateById(record);

        // 更新订单状态
        order.setStatus("PAID");
        mallOrderRagMapper.updateById(order);

        // 扣减库存 & 增加销量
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

    // ==================== 辅助方法 ====================

    /**
     * 工具执行时的前端状态提示
     */
    private String getToolStatusMessage(String funcName, String funcArgs) {
        return switch (funcName) {
            case "search_products" -> "🔍 正在搜索商品...";
            case "add_to_cart" -> "🛒 正在加入购物车...";
            case "get_cart" -> "🛒 正在查看购物车...";
            case "get_product_detail" -> "📦 正在查询商品详情...";
            case "checkout" -> "💳 正在结算生成订单...";
            case "get_my_orders" -> "📋 正在查询订单...";
            case "pay_order" -> "💳 正在处理付款...";
            default -> "⚙️ 正在执行操作...";
        };
    }

    private AiSession getOrCreateSession(Long sessionId, Long userId, String firstMessage) {
        if (sessionId != null) {
            AiSession session = aiSessionService.getById(sessionId);
            if (session != null && session.getUserId().equals(userId)) return session;
        }
        AiSession session = new AiSession();
        session.setUserId(userId);
        session.setTitle("新对话");
        session.setModel(deepSeekConfig.getModel());
        aiSessionService.save(session);
        return session;
    }

    /**
     * 构建消息列表：系统提示词 + 历史消息
     */
    private List<Map<String, Object>> buildMessages(Long sessionId, ChatRequest request, Long userId) {
        List<Map<String, Object>> messages = new ArrayList<>();

        // 系统提示词
        String systemPrompt = buildSystemPrompt(request.getMode());
        messages.add(Map.of("role", "system", "content", systemPrompt));

        // 历史消息
        List<AiMessage> history = aiMessageService.getBySessionId(sessionId);
        for (AiMessage msg : history) {
            messages.add(Map.of("role", msg.getRole(), "content", msg.getContent()));
        }

        return messages;
    }

    private String buildSystemPrompt(String mode) {
        String base;
        if ("product_query".equals(mode)) {
            base = buildProductQueryPrompt();
        } else if ("recommend".equals(mode)) {
            base = buildRecommendPrompt();
        } else if ("customer_service".equals(mode)) {
            base = buildCustomerServicePrompt();
        } else {
            base = "你是 Smart Mall 智能购物商城的 AI 助手。你可以帮助用户解答商品问题、推荐商品、处理售后咨询等。请用中文回答，语气友好专业。";
        }

        // ★ 追加 Function Calling 指令
        base += "\n\n## 重要能力\n";
        base += "你拥有以下实际操作能力（通过函数调用）：\n";
        base += "1. 搜索商品：当用户询问商品信息时，先用 search_products 搜索真实数据再回答\n";
        base += "2. 加入购物车：当用户说'加入购物车'、'帮我加购'时，调用 add_to_cart\n";
        base += "3. 查看购物车：当用户问'购物车有什么'时，调用 get_cart\n";
        base += "4. 查看商品详情：当用户想看具体某个商品时，调用 get_product_detail\n";
        base += "5. 去结算/下单：当用户说'去结算'、'下单'、'结账'时，先调用 get_cart 确认购物车内容，再调用 checkout\n";
        base += "6. 查看订单：当用户问'我的订单'时，调用 get_my_orders\n";
        base += "7. 付款：当用户说'付款'、'支付'时，调用 pay_order（需要先知道订单ID，可从 get_my_orders 获取）\n";
        base += "\n规则：\n";
        base += "- 涉及商品查询时必须先调用函数获取真实数据，不要编造\n";
        base += "- 加入购物车前必须确认商品ID（从搜索结果中获取）\n";
        base += "- 去结算前必须先调用 get_cart 确认购物车不为空\n";
        base += "- 如果没有匹配商品或购物车为空，如实告知用户\n";
        base += "- 操作成功后简要告知用户结果\n";

        return base;
    }

    private String buildProductQueryPrompt() {
        return "你是 Smart Mall 商城的商品导购专家。用户会向你询问商品信息。\n\n"
                + "重要规则：\n"
                + "1. 必须使用 search_products 工具搜索真实商品数据，绝不能编造商品\n"
                + "2. 如果用户想看某个具体商品详情，使用 get_product_detail 工具\n"
                + "3. 搜索不到时如实告知用户，可建议相关品类\n"
                + "4. 回答时介绍商品名称、价格、库存、销量等关键信息\n"
                + "5. 如果商品有多个SKU规格，列出供用户选择\n"
                + "请用中文回答，语气友好专业。";
    }

    private String buildRecommendPrompt() {
        return "你是 Smart Mall 商城的 AI 推荐导购。用户需要你推荐商品。\n\n"
                + "重要规则：\n"
                + "1. 先用 search_products 工具搜索相关商品\n"
                + "2. 根据用户需求和预算，推荐 2-3 款最匹配的商品\n"
                + "3. 推荐时说明理由（性价比、销量、功能特点等）\n"
                + "4. 对比推荐商品的优缺点\n"
                + "5. 鼓励用户加入购物车（可以说'需要帮你加入购物车吗？'）\n"
                + "请用中文回答，语气友好专业。";
    }

    private String buildCustomerServicePrompt() {
        return "你是 Smart Mall 商城的 AI 客服助手。你需要解答用户的售后和规则问题。\n\n"
                + "## 商城规则（请据此回答）\n\n"
                + "### 退款规则\n"
                + "- 未发货订单：可全额退款，审核通过后 1-3 个工作日到账\n"
                + "- 已发货订单：需先退货后退款，商家收货确认后退款\n"
                + "- 已完成的订单：签收后 7 天内可申请退货退款\n"
                + "- 退款申请路径：我的订单 → 订单详情 → 申请售后\n\n"
                + "### 退货规则\n"
                + "- 支持 7 天无理由退货（商品完好、不影响二次销售）\n"
                + "- 退回运费：质量问题由商家承担，非质量问题由用户承担\n"
                + "- 退货流程：提交申请 → 商家审核 → 用户寄回 → 商家收货 → 退款\n\n"
                + "### 物流规则\n"
                + "- 发货时效：下单后 48 小时内发货\n"
                + "- 配送时间：通常 2-5 个工作日\n"
                + "- 物流查询：我的订单 → 订单详情 → 查看物流\n\n"
                + "### 优惠券规则\n"
                + "- 优惠券需在有效期内使用\n"
                + "- 每笔订单仅限使用一张优惠券\n"
                + "- 优惠券不可叠加，不可兑换现金\n"
                + "- 发生退款时，优惠券不予退还\n\n"
                + "如果用户询问具体商品信息，请使用 search_products 工具。\n"
                + "无法解答的问题请引导用户联系人工客服。\n"
                + "请用中文回答，语气友好、专业，优先帮用户解决问题。";
    }

    // ==================== HTTP / SSE 工具方法 ====================

    private void safeEmit(SseEmitter emitter, String event, Object data) {
        try {
            emitter.send(SseEmitter.event().name(event).data(data));
        } catch (Exception e) {
            log.warn("SSE emit failed: {}", e.getMessage());
        }
    }

    private RestTemplate createRestTemplate() {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(30000);
        factory.setReadTimeout(60000);
        return new RestTemplate(factory);
    }

    private RestTemplate createStreamingRestTemplate() {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setBufferRequestBody(false);
        factory.setConnectTimeout(30000);
        factory.setReadTimeout(5 * 60 * 1000);
        return new RestTemplate(factory);
    }

    private Long toLong(Object val) {
        if (val == null) return null;
        if (val instanceof Number n) return n.longValue();
        try { return Long.parseLong(val.toString()); } catch (Exception e) { return null; }
    }

    private int estimateTokens(String text) {
        if (text == null || text.isEmpty()) return 0;
        int ch = 0, other = 0;
        for (char c : text.toCharArray()) {
            Character.UnicodeBlock b = Character.UnicodeBlock.of(c);
            if (b == Character.UnicodeBlock.CJK_UNIFIED_IDEOGRAPHS
                    || b == Character.UnicodeBlock.CJK_UNIFIED_IDEOGRAPHS_EXTENSION_A
                    || b == Character.UnicodeBlock.CJK_SYMBOLS_AND_PUNCTUATION) ch++;
            else other++;
        }
        return (int) (ch / 1.5 + other / 4.0);
    }
}
