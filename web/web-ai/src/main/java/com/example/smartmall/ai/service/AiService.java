package com.example.smartmall.ai.service;

import com.example.smartmall.ai.dto.ChatRequest;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

/**
 * AI 核心服务接口
 */
public interface AiService {

    /**
     * SSE 流式聊天
     *
     * @param request 聊天请求
     * @param userId  当前用户ID
     * @return SseEmitter
     */
    SseEmitter chatStream(ChatRequest request, Long userId);
}
