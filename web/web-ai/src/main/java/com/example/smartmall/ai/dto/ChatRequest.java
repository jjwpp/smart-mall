package com.example.smartmall.ai.dto;

import lombok.Data;

/**
 * AI 聊天请求
 */
@Data
public class ChatRequest {

    /** 会话ID（可为空，为空则创建新会话） */
    private Long sessionId;

    /** 用户消息内容 */
    private String message;

    /** 对话模式：chat=自由对话, product_query=商品问答, recommend=商品推荐, customer_service=客服 */
    private String mode;
}
