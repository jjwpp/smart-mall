package com.example.smartmall.ai.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.smartmall.ai.dto.ChatRequest;
import com.example.smartmall.ai.dto.SessionResponse;
import com.example.smartmall.ai.entity.AiMessage;
import com.example.smartmall.ai.entity.AiSession;
import com.example.smartmall.ai.service.AiMessageService;
import com.example.smartmall.ai.service.AiService;
import com.example.smartmall.ai.service.AiSessionService;
import com.example.smartmall.common.result.Result;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.util.List;
import java.util.stream.Collectors;

/**
 * AI 智能助手控制器 — 统一管理 /api/ai/* 接口
 */
@Tag(name = "AI 智能助手")
@RestController
@RequestMapping("/api/ai")
public class AiChatController {

    private static final Logger log = LoggerFactory.getLogger(AiChatController.class);

    @Resource
    private AiService aiService;

    @Resource
    private AiSessionService aiSessionService;

    @Resource
    private AiMessageService aiMessageService;

    /**
     * 从请求中获取当前用户ID（由拦截器设置）
     */
    private Long getUserId(HttpServletRequest request) {
        return (Long) request.getAttribute("userId");
    }

    // ==================== 聊天接口 ====================

    @Operation(summary = "SSE 流式聊天（支持多模式：chat / product_query / recommend / customer_service）")
    @PostMapping(value = "/chat/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter chatStream(@RequestBody ChatRequest request, HttpServletRequest httpRequest) {
        Long userId = getUserId(httpRequest);
        log.info("AI chat stream - userId: {}, sessionId: {}, mode: {}", userId, request.getSessionId(), request.getMode());
        return aiService.chatStream(request, userId);
    }

    // ==================== 会话管理 ====================

    @Operation(summary = "查询当前用户的会话列表")
    @GetMapping("/sessions")
    public Result<List<SessionResponse>> listSessions(HttpServletRequest request) {
        Long userId = getUserId(request);
        List<AiSession> sessions = aiSessionService.list(
                new LambdaQueryWrapper<AiSession>()
                        .eq(AiSession::getUserId, userId)
                        .orderByDesc(AiSession::getUpdatedAt));
        List<SessionResponse> result = sessions.stream().map(s -> {
            SessionResponse r = new SessionResponse();
            r.setId(s.getId());
            r.setTitle(s.getTitle());
            r.setModel(s.getModel());
            r.setCreatedAt(s.getCreatedAt());
            r.setUpdatedAt(s.getUpdatedAt());
            return r;
        }).collect(Collectors.toList());
        return Result.ok(result);
    }

    @Operation(summary = "查询会话的消息记录")
    @GetMapping("/sessions/{sessionId}/messages")
    public Result<List<AiMessage>> getMessages(@PathVariable Long sessionId, HttpServletRequest request) {
        Long userId = getUserId(request);
        // 验证会话归属
        AiSession session = aiSessionService.getById(sessionId);
        if (session == null || !session.getUserId().equals(userId)) {
            return Result.fail(403, "无权访问该会话");
        }
        return Result.ok(aiMessageService.getBySessionId(sessionId));
    }

    @Operation(summary = "删除会话（同时删除消息记录）")
    @DeleteMapping("/sessions/{sessionId}")
    public Result<Void> deleteSession(@PathVariable Long sessionId, HttpServletRequest request) {
        Long userId = getUserId(request);
        AiSession session = aiSessionService.getById(sessionId);
        if (session == null || !session.getUserId().equals(userId)) {
            return Result.fail(403, "无权删除该会话");
        }
        // 先删除消息，再删除会话
        aiMessageService.deleteBySessionId(sessionId);
        aiSessionService.removeById(sessionId);
        return Result.ok();
    }

    // ==================== 健康检查 ====================

    @Operation(summary = "AI 服务健康检查")
    @GetMapping("/health")
    public Result<String> health() {
        return Result.ok("AI 服务运行正常");
    }
}
