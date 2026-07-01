package com.example.smartmall.ai.config;

import dev.langchain4j.memory.ChatMemory;
import dev.langchain4j.memory.chat.ChatMemoryProvider;
import dev.langchain4j.memory.chat.MessageWindowChatMemory;
import dev.langchain4j.store.memory.chat.ChatMemoryStore;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * AI 组件配置 — ChatMemory、ChatMemoryProvider
 */
@Configuration
public class AiConfig {

    /**
     * 内存版 ChatMemoryStore，用于存储会话消息。
     * 后续可替换为 RedisChatMemoryStore 实现持久化。
     */
    @Bean
    public ChatMemoryStore chatMemoryStore() {
        return new InMemoryChatMemoryStore();
    }

    /**
     * 单会话 ChatMemory（无 memoryId 场景的默认值）
     */
    @Bean
    public ChatMemory chatMemory() {
        return MessageWindowChatMemory.builder()
                .maxMessages(20)
                .build();
    }

    /**
     * ChatMemoryProvider — 为每个 memoryId 创建独立的 MessageWindowChatMemory，
     * 所有会话共享同一个 ChatMemoryStore 作为持久化后端。
     */
    @Bean
    public ChatMemoryProvider chatMemoryProvider(ChatMemoryStore chatMemoryStore) {
        return memoryId -> MessageWindowChatMemory.builder()
                .id(memoryId)
                .maxMessages(20)
                .chatMemoryStore(chatMemoryStore)
                .build();
    }

    /**
     * 基于 ConcurrentHashMap 的内存版 ChatMemoryStore。
     */
    static class InMemoryChatMemoryStore implements ChatMemoryStore {

        private final Map<Object, List<dev.langchain4j.data.message.ChatMessage>> store = new ConcurrentHashMap<>();

        @Override
        public List<dev.langchain4j.data.message.ChatMessage> getMessages(Object memoryId) {
            return store.getOrDefault(memoryId, List.of());
        }

        @Override
        public void updateMessages(Object memoryId, List<dev.langchain4j.data.message.ChatMessage> messages) {
            store.put(memoryId, messages);
        }

        @Override
        public void deleteMessages(Object memoryId) {
            store.remove(memoryId);
        }
    }
}
