package com.example.smartmall.ai.dto;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 会话列表响应
 */
@Data
public class SessionResponse {

    private Long id;
    private String title;
    private String model;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
