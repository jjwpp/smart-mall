package com.example.smartmall.ai.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.example.smartmall.ai.entity.AiMessage;
import com.example.smartmall.ai.mapper.AiMessageMapper;
import com.example.smartmall.ai.service.AiMessageService;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class AiMessageServiceImpl extends ServiceImpl<AiMessageMapper, AiMessage> implements AiMessageService {

    @Override
    public List<AiMessage> getBySessionId(Long sessionId) {
        LambdaQueryWrapper<AiMessage> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(AiMessage::getSessionId, sessionId)
                .orderByAsc(AiMessage::getCreatedAt);
        return list(wrapper);
    }

    @Override
    public void deleteBySessionId(Long sessionId) {
        LambdaQueryWrapper<AiMessage> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(AiMessage::getSessionId, sessionId);
        remove(wrapper);
    }
}
