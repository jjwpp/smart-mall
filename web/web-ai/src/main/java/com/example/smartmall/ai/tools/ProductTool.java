package com.example.smartmall.ai.tools;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.smartmall.ai.mapper.ProductRagMapper;
import com.example.smartmall.ai.mapper.ProductSkuRagMapper;
import com.example.smartmall.model.entity.Product;
import com.example.smartmall.model.entity.ProductSku;
import com.fasterxml.jackson.databind.ObjectMapper;
import dev.langchain4j.agent.tool.P;
import dev.langchain4j.agent.tool.Tool;
import dev.langchain4j.data.segment.TextSegment;
import dev.langchain4j.rag.content.Content;
import dev.langchain4j.rag.content.retriever.ContentRetriever;
import dev.langchain4j.rag.query.Query;
import jakarta.annotation.Resource;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.*;
import java.util.stream.Collectors;

@Component
public class ProductTool {

    private static final Logger log = LoggerFactory.getLogger(ProductTool.class);

    @Resource
    private ProductRagMapper productRagMapper;

    @Resource
    private ProductSkuRagMapper productSkuRagMapper;

    @Autowired(required = false)
    private ContentRetriever contentRetriever;

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Tool("根据关键词搜索商城商品，返回匹配的商品名称、价格、库存、销量等信息。当用户询问商品信息、想找某类商品时调用")
    public String searchProducts(@P("搜索关键词，如商品名称、品类名") String keyword) {
        List<Product> products;

        // 优先使用 RAG 语义搜索
        if (contentRetriever != null) {
            products = searchByRag(keyword);
            if (!products.isEmpty()) {
                log.info("RAG semantic search found {} products for: {}", products.size(), keyword);
                return buildResult(products);
            }
        }

        // 回退到 SQL LIKE 搜索
        log.info("RAG search empty, falling back to SQL LIKE for: {}", keyword);
        products = searchBySqlLike(keyword);
        return buildResult(products);
    }

    /**
     * 通过 RAG 向量检索 + MySQL 回查获取完整商品信息
     */
    private List<Product> searchByRag(String keyword) {
        try {
            List<Content> contents = contentRetriever.retrieve(Query.from(keyword));
            if (contents.isEmpty()) return List.of();

            // 从检索结果中提取 product_id，去重并限制数量
            Set<Long> productIds = contents.stream()
                    .map(Content::textSegment)
                    .map(TextSegment::metadata)
                    .map(m -> m.toMap().get("product_id"))
                    .filter(Objects::nonNull)
                    .map(Object::toString)
                    .map(Long::parseLong)
                    .distinct()
                    .limit(10)
                    .collect(Collectors.toCollection(LinkedHashSet::new));

            if (productIds.isEmpty()) return List.of();

            // 从 MySQL 获取完整商品数据
            return productRagMapper.selectList(
                    new LambdaQueryWrapper<Product>()
                            .in(Product::getId, productIds)
                            .eq(Product::getStatus, 1)
                            .orderByDesc(Product::getSales));
        } catch (Exception e) {
            log.warn("RAG search failed, will fall back to SQL: {}", e.getMessage());
            return List.of();
        }
    }

    /**
     * SQL LIKE 模糊搜索（兜底方案）
     */
    private List<Product> searchBySqlLike(String keyword) {
        List<Product> products = productRagMapper.selectList(
                new LambdaQueryWrapper<Product>()
                        .eq(Product::getStatus, 1)
                        .like(Product::getName, keyword)
                        .orderByDesc(Product::getSales)
                        .last("LIMIT 10"));

        if (products.isEmpty()) {
            products = productRagMapper.selectList(
                    new LambdaQueryWrapper<Product>()
                            .eq(Product::getStatus, 1)
                            .last("LIMIT 10"));
            products = products.stream()
                    .filter(p -> p.getName() != null && p.getName().contains(keyword))
                    .limit(5)
                    .toList();
        }
        return products;
    }

    /**
     * 构建返回结果 JSON
     */
    private String buildResult(List<Product> products) {
        List<Map<String, Object>> result = new ArrayList<>();
        for (Product p : products) {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("product_id", p.getId());
            item.put("name", p.getName());
            item.put("subtitle", p.getSubtitle());
            item.put("price", p.getPrice());
            item.put("stock", p.getStock());
            item.put("sales", p.getSales());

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

    @Tool("获取指定商品的详细信息，包括SKU规格、描述等。当用户想了解某个具体商品的详情时调用")
    public String getProductDetail(@P("商品ID") Long productId) {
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
}
