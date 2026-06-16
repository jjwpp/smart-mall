package com.example.smartmall.ai.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.example.smartmall.ai.entity.AiSession;
import com.example.smartmall.ai.mapper.AiSessionMapper;
import com.example.smartmall.ai.service.AiSessionService;
import org.springframework.stereotype.Service;

@Service
public class AiSessionServiceImpl extends ServiceImpl<AiSessionMapper, AiSession> implements AiSessionService {
}
