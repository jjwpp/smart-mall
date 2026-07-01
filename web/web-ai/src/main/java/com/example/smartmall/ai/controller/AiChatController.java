package com.example.smartmall.ai.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.smartmall.ai.aiService.AiAssistantService;
import com.example.smartmall.ai.dto.ChatRequest;
import com.example.smartmall.ai.dto.SessionResponse;
import com.example.smartmall.ai.entity.AiMessage;
import com.example.smartmall.ai.entity.AiSession;
import com.example.smartmall.ai.service.AiMessageService;
import com.example.smartmall.ai.service.AiSessionService;
import com.example.smartmall.ai.tools.UserContext;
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
import reactor.core.publisher.Flux;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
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
    private AiAssistantService aiAssistantService;

    @Resource
    private AiSessionService aiSessionService;

    @Resource
    private AiMessageService aiMessageService;

    /**
     * 从请求中获取当前用户ID（由拦截器设置），未登录则抛异常。
     */
    private Long getUserId(HttpServletRequest request) {
        Long userId = (Long) request.getAttribute("userId");
        if (userId == null) {
            throw new IllegalStateException("未登录或登录已过期");
        }
        return userId;
    }

    // ==================== 聊天接口 ====================

    @Operation(summary = "SSE 流式聊天（支持多模式：chat / product_query / recommend / customer_service）")
    @PostMapping(value = "/chat/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter chatStream(@RequestBody ChatRequest request, HttpServletRequest httpRequest) {
        Long userId = getUserId(httpRequest);
        log.info("AI chat stream - userId: {}, sessionId: {}, mode: {}", userId, request.getSessionId(), request.getMode());

        SseEmitter emitter = new SseEmitter(5 * 60 * 1000L);

        // 1. 获取或创建会话
        AiSession session = getOrCreateSession(request.getSessionId(), userId, request.getMessage());

        // 2. 保存用户消息
        AiMessage userMsg = new AiMessage();
        userMsg.setSessionId(session.getId());
        userMsg.setRole("user");
        userMsg.setContent(request.getMessage());
        userMsg.setTokens(0);
        aiMessageService.save(userMsg);

        // 3. 设置用户上下文（Tool 类通过 UserContext 获取 userId）
        UserContext.set(userId);

        // 4. 使用 memoryId = sessionId 作为会话标识
        String memoryId = session.getId().toString();
        Flux<String> flux = aiAssistantService.chat(memoryId, request.getMessage());

        // 5. 订阅 Flux，转换为 SseEmitter 事件流
        StringBuilder fullResponse = new StringBuilder();
        flux.subscribe(
                content -> {
                    fullResponse.append(content);
                    Map<String, String> eventData = new LinkedHashMap<>();
                    eventData.put("content", content);
                    safeEmit(emitter, "message", eventData);
                },
                error -> {
                    log.error("AI chat error", error);
                    safeEmit(emitter, "error", "AI 服务异常: " + error.getMessage());
                    try { emitter.completeWithError(error); } catch (Exception ignored) {}
                    UserContext.clear();
                },
                () -> {
                    // 流式完成：保存 AI 回复、更新会话标题、发送 done 事件
                    try {
                        String finalContent = fullResponse.toString();
                        if (!finalContent.isEmpty()) {
                            AiMessage assistantMsg = new AiMessage();
                            assistantMsg.setSessionId(session.getId());
                            assistantMsg.setRole("assistant");
                            assistantMsg.setContent(finalContent);
                            assistantMsg.setTokens(estimateTokens(finalContent));
                            aiMessageService.save(assistantMsg);
                        }

                        if ("新对话".equals(session.getTitle())) {
                            String title = request.getMessage();
                            if (title.length() > 20) title = title.substring(0, 20) + "...";
                            session.setTitle(title);
                            aiSessionService.updateById(session);
                        }

                        Map<String, Object> doneData = new LinkedHashMap<>();
                        doneData.put("sessionId", session.getId());
                        safeEmit(emitter, "done", doneData);
                        emitter.complete();
                    } catch (Exception e) {
                        log.error("Failed to save AI message", e);
                        try { emitter.complete(); } catch (Exception ignored) {}
                    } finally {
                        UserContext.clear();
                    }
                }
        );

        return emitter;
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

    // ==================== 异常处理 ====================

    @ExceptionHandler(IllegalStateException.class)
    public Result<Void> handleUnauthorized(IllegalStateException e) {
        return Result.fail(401, e.getMessage());
    }

    // ==================== 辅助方法 ====================

    private AiSession getOrCreateSession(Long sessionId, Long userId, String firstMessage) {
        if (sessionId != null) {
            AiSession session = aiSessionService.getById(sessionId);
            if (session != null && session.getUserId().equals(userId)) return session;
        }
        AiSession session = new AiSession();
        session.setUserId(userId);
        session.setTitle("新对话");
        session.setModel("deepseek-chat");
        aiSessionService.save(session);
        return session;
    }

    private void safeEmit(SseEmitter emitter, String event, Object data) {
        try {
            emitter.send(SseEmitter.event().name(event).data(data));
        } catch (Exception e) {
            log.warn("SSE emit failed: {}", e.getMessage());
        }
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
