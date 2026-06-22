-- ============================================================================
-- Smart Mall 数据库初始化脚本
-- 执行方式: mysql -u root -p < database/schema.sql
--          mysql -u root -p < database/seed.sql
-- ============================================================================

CREATE DATABASE IF NOT EXISTS smart_mall
    DEFAULT CHARACTER SET utf8mb4
    DEFAULT COLLATE utf8mb4_unicode_ci;

USE smart_mall;

-- ==================== 清理旧表（按依赖顺序） ====================
DROP TABLE IF EXISTS ai_message;
DROP TABLE IF EXISTS ai_session;
DROP TABLE IF EXISTS user_favorite;
DROP TABLE IF EXISTS product_review;
DROP TABLE IF EXISTS after_sale;
DROP TABLE IF EXISTS payment_record;
DROP TABLE IF EXISTS order_item;
DROP TABLE IF EXISTS mall_order;
DROP TABLE IF EXISTS cart_item;
DROP TABLE IF EXISTS product_sku;
DROP TABLE IF EXISTS product;
DROP TABLE IF EXISTS product_category;
DROP TABLE IF EXISTS user_coupon;
DROP TABLE IF EXISTS coupon_info;
DROP TABLE IF EXISTS user_address;
DROP TABLE IF EXISTS sys_user_role;
DROP TABLE IF EXISTS sys_role;
DROP TABLE IF EXISTS sys_user;

-- ==================== 用户与认证 ====================

CREATE TABLE sys_user (
    id          BIGINT PRIMARY KEY AUTO_INCREMENT,
    username    VARCHAR(64)  NOT NULL UNIQUE      COMMENT '用户名',
    password    VARCHAR(255) NOT NULL             COMMENT '加密后的密码（MD5），邮箱验证码登录可为空',
    nickname    VARCHAR(64)  NOT NULL             COMMENT '昵称',
    phone       VARCHAR(32)  UNIQUE              COMMENT '手机号',
    email       VARCHAR(128) UNIQUE              COMMENT '邮箱（验证码登录唯一标识）',
    avatar      VARCHAR(500)                      COMMENT '头像URL',
    status      TINYINT      NOT NULL DEFAULT 1  COMMENT '状态：1启用，0禁用',
    created_at  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_sys_user_email (email),
    INDEX idx_sys_user_phone (phone),
    INDEX idx_sys_user_status (status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='用户账号表';

CREATE TABLE sys_role (
    id          BIGINT      PRIMARY KEY AUTO_INCREMENT,
    role_code   VARCHAR(64) NOT NULL UNIQUE      COMMENT '角色编码（ADMIN / USER）',
    role_name   VARCHAR(64) NOT NULL             COMMENT '角色名称',
    created_at  DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at  DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='角色表';

CREATE TABLE sys_user_role (
    id          BIGINT   PRIMARY KEY AUTO_INCREMENT,
    user_id     BIGINT   NOT NULL COMMENT '用户ID',
    role_id     BIGINT   NOT NULL COMMENT '角色ID',
    created_at  DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at  DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    UNIQUE KEY uk_user_role (user_id, role_id),
    INDEX idx_user_role_user_id (user_id),
    INDEX idx_user_role_role_id (role_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='用户角色关联表';

-- ==================== 业务表 ====================

-- 用户收货地址
CREATE TABLE user_address (
    id              BIGINT       PRIMARY KEY AUTO_INCREMENT,
    user_id         BIGINT       NOT NULL                COMMENT '用户ID',
    receiver_name   VARCHAR(64)  NOT NULL                COMMENT '收货人',
    receiver_phone  VARCHAR(32)  NOT NULL                COMMENT '收货手机号',
    province        VARCHAR(64)  NOT NULL                COMMENT '省份',
    city            VARCHAR(64)  NOT NULL                COMMENT '城市',
    district        VARCHAR(64)  NOT NULL                COMMENT '区县',
    detail          VARCHAR(255) NOT NULL                COMMENT '详细地址',
    is_default      TINYINT      NOT NULL DEFAULT 0      COMMENT '是否默认地址：1是，0否',
    created_at      DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at      DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_user_address_user_id (user_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='用户收货地址表';

-- 商品分类
CREATE TABLE product_category (
    id          BIGINT      PRIMARY KEY AUTO_INCREMENT,
    parent_id   BIGINT      NOT NULL DEFAULT 0          COMMENT '父分类ID，0表示一级分类',
    name        VARCHAR(128) NOT NULL                   COMMENT '分类名称',
    sort_order  INT         NOT NULL DEFAULT 0          COMMENT '排序值（升序）',
    status      TINYINT     NOT NULL DEFAULT 1          COMMENT '状态：1启用，0禁用',
    created_at  DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at  DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_product_category_parent_id (parent_id),
    INDEX idx_product_category_sort (sort_order)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='商品分类表';

-- 商品主表
CREATE TABLE product (
    id          BIGINT         PRIMARY KEY AUTO_INCREMENT,
    category_id BIGINT         NOT NULL                  COMMENT '分类ID',
    name        VARCHAR(255)   NOT NULL                  COMMENT '商品名称',
    subtitle    VARCHAR(255)                            COMMENT '商品副标题',
    description TEXT                                    COMMENT '商品详情（支持HTML）',
    cover_url   VARCHAR(500)                            COMMENT '封面图URL',
    price       DECIMAL(10, 2) NOT NULL                 COMMENT '默认售价',
    stock       INT            NOT NULL DEFAULT 0        COMMENT '总库存（汇总SKU库存）',
    sales       INT            NOT NULL DEFAULT 0        COMMENT '累计销量',
    status      TINYINT        NOT NULL DEFAULT 1        COMMENT '状态：1上架，0下架',
    created_at  DATETIME       NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at  DATETIME       NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_product_category_id (category_id),
    INDEX idx_product_status (status),
    INDEX idx_product_name (name)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='商品主表';

-- 商品SKU（规格）
CREATE TABLE product_sku (
    id          BIGINT         PRIMARY KEY AUTO_INCREMENT,
    product_id  BIGINT         NOT NULL                  COMMENT '商品ID',
    sku_name    VARCHAR(128)   NOT NULL                  COMMENT 'SKU名称（如：红色-XL）',
    image_url   VARCHAR(500)                            COMMENT 'SKU图片URL',
    specs       JSON                                    COMMENT '规格组合（如：{"颜色":"红色","尺寸":"XL"}）',
    price       DECIMAL(10, 2) NOT NULL                 COMMENT 'SKU售价（覆盖商品默认价）',
    stock       INT            NOT NULL DEFAULT 0        COMMENT 'SKU库存',
    status      TINYINT        NOT NULL DEFAULT 1        COMMENT '状态：1启用，0禁用',
    created_at  DATETIME       NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at  DATETIME       NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_sku_product_id (product_id),
    INDEX idx_sku_status (status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='商品SKU表';

-- 购物车
CREATE TABLE cart_item (
    id          BIGINT   PRIMARY KEY AUTO_INCREMENT,
    user_id     BIGINT   NOT NULL COMMENT '用户ID',
    product_id  BIGINT   NOT NULL COMMENT '商品ID',
    sku_id      BIGINT   DEFAULT NULL COMMENT 'SKU ID（可为空，表示未选规格）',
    quantity    INT      NOT NULL DEFAULT 1  COMMENT '购买数量',
    selected    TINYINT  NOT NULL DEFAULT 1  COMMENT '是否选中：1是，0否',
    created_at  DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at  DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    -- 注意：MySQL 中 UNIQUE 索引不阻止重复 NULL，无SKU商品的防重由应用层处理
    UNIQUE KEY uk_cart_user_product_sku (user_id, product_id, sku_id),
    INDEX idx_cart_item_user_id (user_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='购物车表';

-- 订单主表
CREATE TABLE mall_order (
    id           BIGINT         PRIMARY KEY AUTO_INCREMENT,
    order_no     VARCHAR(64)    NOT NULL UNIQUE          COMMENT '订单号',
    user_id      BIGINT         NOT NULL                 COMMENT '用户ID',
    address_id   BIGINT         NOT NULL                 COMMENT '收货地址ID',
    total_amount DECIMAL(10, 2) NOT NULL                 COMMENT '订单总金额',
    pay_amount   DECIMAL(10, 2) NOT NULL                 COMMENT '应付金额',
    status       VARCHAR(32)    NOT NULL DEFAULT 'PENDING_PAYMENT'
                  COMMENT '订单状态：PENDING_PAYMENT 待付款 / PAID 已付款 / SHIPPED 已发货 / COMPLETED 已完成 / CANCELLED 已取消',
    created_at   DATETIME       NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at   DATETIME       NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_mall_order_user_id (user_id),
    INDEX idx_mall_order_status (status),
    INDEX idx_mall_order_no (order_no)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='订单主表';

-- 订单明细
CREATE TABLE order_item (
    id            BIGINT         PRIMARY KEY AUTO_INCREMENT,
    order_id      BIGINT         NOT NULL                 COMMENT '订单ID',
    product_id    BIGINT         NOT NULL                 COMMENT '商品ID',
    sku_id        BIGINT         DEFAULT NULL             COMMENT 'SKU ID',
    product_name  VARCHAR(255)   NOT NULL                 COMMENT '下单时商品名称快照',
    sku_name      VARCHAR(128)                            COMMENT '下单时SKU名称快照',
    product_price DECIMAL(10, 2) NOT NULL                 COMMENT '下单时商品单价',
    quantity      INT            NOT NULL                 COMMENT '购买数量',
    created_at    DATETIME       NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at    DATETIME       NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_order_item_order_id (order_id),
    INDEX idx_order_item_product_id (product_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='订单明细表';

-- 支付记录
CREATE TABLE payment_record (
    id          BIGINT         PRIMARY KEY AUTO_INCREMENT,
    order_id    BIGINT         NOT NULL                  COMMENT '订单ID',
    payment_no  VARCHAR(64)    NOT NULL UNIQUE           COMMENT '支付流水号',
    trade_no    VARCHAR(64)                              COMMENT '支付宝交易号',
    channel     VARCHAR(32)    NOT NULL DEFAULT 'ALIPAY_SANDBOX'
                               COMMENT '支付渠道',
    amount      DECIMAL(10, 2) NOT NULL                  COMMENT '支付金额',
    status      VARCHAR(32)    NOT NULL DEFAULT 'UNPAID'
                               COMMENT '支付状态：UNPAID 未支付 / PAID 已支付 / REFUNDED 已退款',
    paid_at     DATETIME       NULL                      COMMENT '支付完成时间',
    created_at  DATETIME       NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at  DATETIME       NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_payment_record_order_id (order_id),
    INDEX idx_payment_record_status (status),
    INDEX idx_payment_record_no (payment_no)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='支付记录表';

-- 售后申请
CREATE TABLE after_sale (
    id            BIGINT       PRIMARY KEY AUTO_INCREMENT,
    after_sale_no VARCHAR(64)  NOT NULL UNIQUE            COMMENT '售后单号',
    user_id       BIGINT       NOT NULL                   COMMENT '申请用户ID',
    order_id      BIGINT       NOT NULL                   COMMENT '关联订单ID',
    order_item_id BIGINT                                  COMMENT '订单商品ID',
    type          VARCHAR(32)  NOT NULL                   COMMENT '售后类型：RETURN_REFUND 退货退款 / REFUND_ONLY 仅退款',
    reason        VARCHAR(500)                            COMMENT '申请原因',
    description   TEXT                                    COMMENT '问题描述',
    image_urls    TEXT                                    COMMENT '凭证图片JSON数组',
    refund_amount DECIMAL(10,2) NOT NULL                  COMMENT '退款金额',
    status        VARCHAR(32)  NOT NULL DEFAULT 'PENDING_REVIEW'
                               COMMENT '状态：PENDING_REVIEW 待审核 / APPROVED 已通过 / REJECTED 已驳回 / CANCELLED 已取消 / COMPLETED 已完成',
    reject_reason VARCHAR(500)                            COMMENT '驳回原因',
    reviewed_by   BIGINT                                  COMMENT '审核人ID',
    reviewed_at   DATETIME                                COMMENT '审核时间',
    created_at    DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at    DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_after_sale_user_id (user_id),
    INDEX idx_after_sale_order_id (order_id),
    INDEX idx_after_sale_status (status),
    UNIQUE KEY uk_order_item (order_id, order_item_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='售后申请表';

-- 用户收藏
CREATE TABLE user_favorite (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    user_id BIGINT NOT NULL,
    product_id BIGINT NOT NULL,
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    UNIQUE KEY uk_user_product (user_id, product_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='用户收藏表';

-- 商品评价
CREATE TABLE product_review (
    id          BIGINT        PRIMARY KEY AUTO_INCREMENT,
    user_id     BIGINT        NOT NULL                   COMMENT '用户ID',
    product_id  BIGINT        NOT NULL                   COMMENT '商品ID',
    order_id    BIGINT        NOT NULL                   COMMENT '订单ID',
    rating      INT           NOT NULL                   COMMENT '评分：1-5',
    content     VARCHAR(1000)                            COMMENT '评价内容',
    created_at  DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at  DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_product_review_product_id (product_id),
    INDEX idx_product_review_user_id (user_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='商品评价表';

-- ==================== 优惠券模块 ====================

-- 优惠券模板（管理员配置）
CREATE TABLE coupon_info (
    id               BIGINT         PRIMARY KEY AUTO_INCREMENT,
    coupon_name      VARCHAR(100)   NOT NULL                    COMMENT '优惠券名称',
    coupon_type      TINYINT        DEFAULT 1                   COMMENT '1满减券',
    condition_amount DECIMAL(10, 2) DEFAULT 0.00               COMMENT '使用门槛金额',
    amount           DECIMAL(10, 2) DEFAULT 0.00               COMMENT '优惠金额',
    total_num        INT            DEFAULT 0                   COMMENT '发行总量',
    receive_num      INT            DEFAULT 0                   COMMENT '已领取数量',
    per_limit        INT            DEFAULT 1                   COMMENT '每人限领次数',
    start_time       DATETIME                                   COMMENT '领取开始时间',
    expire_time      DATETIME                                   COMMENT '有效期截止时间',
    status           TINYINT        DEFAULT 1                   COMMENT '状态：0禁用，1启用',
    create_time      DATETIME       DEFAULT CURRENT_TIMESTAMP,
    updated_at       DATETIME       DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_coupon_info_status (status),
    INDEX idx_coupon_info_time (start_time, expire_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='优惠券模板表';

-- 用户领取的优惠券
CREATE TABLE user_coupon (
    id           BIGINT   PRIMARY KEY AUTO_INCREMENT,
    user_id      BIGINT   NOT NULL COMMENT '用户ID',
    coupon_id    BIGINT   NOT NULL COMMENT '优惠券ID',
    status       TINYINT  DEFAULT 0  COMMENT '状态：0未使用，1已使用，2已过期',
    receive_time DATETIME DEFAULT CURRENT_TIMESTAMP,
    use_time     DATETIME            COMMENT '使用时间',
    order_id     BIGINT              COMMENT '使用的订单ID',
    updated_at   DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_user_coupon_user_id (user_id),
    INDEX idx_user_coupon_status (user_id, status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='用户优惠券表';

-- ==================== AI 智能助手模块 ====================

-- AI 会话表
CREATE TABLE ai_session (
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
CREATE TABLE ai_message (
    id          BIGINT        PRIMARY KEY AUTO_INCREMENT,
    session_id  BIGINT        NOT NULL                  COMMENT '会话ID',
    role        VARCHAR(32)   NOT NULL                  COMMENT '角色：user / assistant / system',
    content     TEXT          NOT NULL                  COMMENT '消息内容',
    tokens      INT           DEFAULT 0                 COMMENT '消耗token数',
    created_at  DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_ai_message_session_id (session_id),
    INDEX idx_ai_message_created (created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='AI消息表';
