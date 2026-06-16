package com.example.smartmall.ai.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.example.smartmall.ai.entity.AiMessage;

import java.util.List;

public interface AiMessageService extends IService<AiMessage> {

    /**
     * 查询会话的所有消息（按时间正序）
     */
    List<AiMessage> getBySessionId(Long sessionId);

    /**
     * 删除会话的所有消息
     */
    void deleteBySessionId(Long sessionId);
}
