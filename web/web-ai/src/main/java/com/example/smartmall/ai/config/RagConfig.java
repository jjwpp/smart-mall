package com.example.smartmall.ai.config;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.smartmall.ai.mapper.ProductRagMapper;
import com.example.smartmall.model.entity.Product;
import dev.langchain4j.community.store.embedding.redis.RedisEmbeddingStore;
import dev.langchain4j.data.document.Document;
import dev.langchain4j.data.document.DocumentSplitter;
import dev.langchain4j.data.document.Metadata;
import dev.langchain4j.data.document.splitter.DocumentSplitters;
import dev.langchain4j.model.embedding.EmbeddingModel;
import dev.langchain4j.rag.content.retriever.ContentRetriever;
import dev.langchain4j.rag.content.retriever.EmbeddingStoreContentRetriever;
import dev.langchain4j.store.embedding.EmbeddingStore;
import dev.langchain4j.store.embedding.EmbeddingStoreIngestor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/**
 * RAG 知识库配置 — 将商品数据向量化存入 Redis，构建语义检索能力。
 * 参照 langchain4j-demo 的 CommonConfig 模式。
 */
@Configuration
public class RagConfig {

    private static final Logger log = LoggerFactory.getLogger(RagConfig.class);

    @Autowired
    private EmbeddingModel embeddingModel;

    @Autowired
    private RedisEmbeddingStore redisEmbeddingStore;

    @Autowired
    private ProductRagMapper productRagMapper;

    /**
     * 商品知识库向量存储 — 启动时从 MySQL 加载商品数据，向量化后存入 Redis
     */
    //不需要每次启动都加载，注释掉，多次加载会重复
    //@Bean
    public EmbeddingStore embeddingStore() {
        log.info("开始加载商品数据到 RAG 知识库...");

        List<Product> products = productRagMapper.selectList(
                new LambdaQueryWrapper<Product>()
                        .eq(Product::getStatus, 1)
                        .isNotNull(Product::getName));

        List<Document> documents = new ArrayList<>();
        for (Product p : products) {
            String text = buildProductDocument(p);
            documents.add(Document.from(text,
                    Metadata.from("product_id", p.getId().toString())));
        }

        log.info("已加载 {} 个商品文档，开始向量化...", documents.size());

        //按照 500 字为一个文档，100 字为一个块进行切分
        DocumentSplitter splitter = DocumentSplitters.recursive(500, 100);
        EmbeddingStoreIngestor ingestor = EmbeddingStoreIngestor.builder()
                .embeddingStore(redisEmbeddingStore)
                .documentSplitter(splitter)
                .embeddingModel(embeddingModel)
                .build();
        ingestor.ingest(documents);

        log.info("RAG 知识库初始化完成 — {} 个商品已向量化", documents.size());
        return redisEmbeddingStore;
    }

    /**
     * 语义检索器 — 基于向量相似度从知识库中检索相关内容
     */
    @Bean
    public ContentRetriever contentRetriever() {
        return EmbeddingStoreContentRetriever.builder()
                .embeddingStore(redisEmbeddingStore)
                .minScore(0.5)// 设置最小分数阈值，过滤掉相似度不高的结果
                .maxResults(5)// 设置最大检索结果数量
                .embeddingModel(embeddingModel)
                .build();
    }

    /**
     * 将商品信息构建为适合向量检索的文本文档
     */
    private String buildProductDocument(Product p) {
        StringBuilder sb = new StringBuilder();
        sb.append("商品名称：").append(p.getName());
        if (p.getSubtitle() != null && !p.getSubtitle().isEmpty()) {
            sb.append("\n副标题：").append(p.getSubtitle());
        }
        if (p.getDescription() != null && !p.getDescription().isEmpty()) {
            // 去掉 HTML 标签，只保留纯文本
            String desc = p.getDescription().replaceAll("<[^>]+>", "").trim();
            if (!desc.isEmpty()) {
                // 限制描述长度，避免单文档过大
                if (desc.length() > 300) {
                    desc = desc.substring(0, 300);
                }
                sb.append("\n描述：").append(desc);
            }
        }
        sb.append("\n价格：¥").append(p.getPrice() != null ? p.getPrice() : BigDecimal.ZERO);
        if (p.getSales() != null && p.getSales() > 0) {
            sb.append("\n销量：").append(p.getSales()).append("件");
        }
        if (p.getStock() != null) {
            sb.append("\n库存：").append(p.getStock()).append("件");
        }
        return sb.toString();
    }
}
