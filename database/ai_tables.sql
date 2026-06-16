-- ============================================================================
-- Smart Mall - AI 智能助手模块 独立建表脚本
-- 执行方式: mysql -u root -p smart_mall < database/ai_tables.sql
-- ============================================================================

USE smart_mall;

-- AI 会话表
CREATE TABLE IF NOT EXISTS ai_session (
    id          BIGINT       PRIMARY KEY AUTO_INCREMENT,
    user_id     BIGINT       NOT NULL                  COMMENT '用户ID',
    title       VARCHAR(255) NOT NULL DEFAULT '新对话'  COMMENT '会话标题',
    model       VARCHAR(64)  NOT NULL DEFAULT 'deepseek-v4-flash' COMMENT '使用的模型',
    created_at  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_ai_session_user_id (user_id),
    INDEX idx_ai_session_updated (updated_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='AI会话表';

-- AI 消息表
CREATE TABLE IF NOT EXISTS ai_message (
    id          BIGINT        PRIMARY KEY AUTO_INCREMENT,
    session_id  BIGINT        NOT NULL                  COMMENT '会话ID',
    role        VARCHAR(32)   NOT NULL                  COMMENT '角色：user / assistant / system',
    content     TEXT          NOT NULL                  COMMENT '消息内容',
    tokens      INT           DEFAULT 0                 COMMENT '消耗token数',
    created_at  DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_ai_message_session_id (session_id),
    INDEX idx_ai_message_created (created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='AI消息表';
