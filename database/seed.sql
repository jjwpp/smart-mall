USE smart_mall;

-- ============================================================================
-- Smart Mall 种子数据
-- 密码使用 MD5 哈希（与 LoginServiceImpl 一致）
-- md5('admin123') = 0192023a7bbd73250516f069df18b500
-- md5('123456')   = e10adc3949ba59abbe56e057f20f883e
-- ============================================================================

-- ==================== 用户账号 ====================
INSERT INTO sys_user (id, username, password, nickname, phone, email, status) VALUES
(1, 'admin',    '0192023a7bbd73250516f069df18b500', '系统管理员', '13800000000', 'admin@smartmall.local', 1),
(2, 'customer', 'e10adc3949ba59abbe56e057f20f883e', '商城用户',   '13900000000', 'customer@smartmall.local', 1);

-- ==================== 角色（代码必须与 LoginServiceImpl / AuthServiceImpl 一致） ====================
INSERT INTO sys_role (id, role_code, role_name) VALUES
(1, 'ADMIN', '管理员'),
(2, 'USER',  '普通用户');   -- ← 改：原来是 CUSTOMER，代码里查的是 USER

-- ==================== 用户-角色关联 ====================
INSERT INTO sys_user_role (user_id, role_id) VALUES
(1, 1),  -- admin → ADMIN
(2, 2);  -- customer → USER

-- ==================== 收货地址 ====================
INSERT INTO user_address (id, user_id, receiver_name, receiver_phone, province, city, district, detail, is_default) VALUES
(1, 2, '张三', '13900000000', '广东省', '广州市', '天河区', '智慧商城实训基地1号楼', 1);

-- ==================== 商品分类 ====================
INSERT INTO product_category (id, parent_id, name, sort_order, status) VALUES
(1, 0, '智能数码', 1, 1),
(2, 0, '生活百货', 2, 1),
(3, 0, '服饰鞋包', 3, 1),
(4, 0, '食品生鲜', 4, 1),
(5, 1, '智能手机', 1, 1),
(6, 1, '智能穿戴', 2, 1);

-- ==================== 商品 ====================
INSERT INTO product (id, category_id, name, subtitle, description, cover_url, price, stock, sales, status) VALUES
(1, 1, 'AI 智能音箱',    '语音助手·家居控制', '<p>搭载最新 AI 语音助手，支持全屋智能家居控制，音质出众。</p>', '', 299.00, 200, 58, 1),
(2, 5, '旗舰智能手机',   '高清摄像·超长续航', '<p>6.7英寸 OLED 屏幕，5000mAh 大电池，一亿像素三摄。</p>',   '', 999.00,  80, 23, 1),
(3, 2, '简约台灯',      '护眼LED·三档调光', '<p>无频闪 LED 光源，触控调光，适合学习和办公使用。</p>',       '',  79.00, 300, 12, 1);

-- ==================== 商品SKU ====================
INSERT INTO product_sku (id, product_id, sku_name, image_url, specs, price, stock, status) VALUES
-- AI 智能音箱
(1, 1, '星空黑', 'https://picsum.photos/seed/speaker-black/400/400', JSON_OBJECT('颜色', '星空黑'), 299.00, 120, 1),
(2, 1, '象牙白', 'https://picsum.photos/seed/speaker-white/400/400', JSON_OBJECT('颜色', '象牙白'), 299.00,  80, 1),
-- 旗舰智能手机
(3, 2, '曜石黑 256G', 'https://picsum.photos/seed/phone-black/400/400', JSON_OBJECT('颜色', '曜石黑', '存储', '256G'), 999.00, 30, 1),
(4, 2, '星云紫 256G', 'https://picsum.photos/seed/phone-purple/400/400', JSON_OBJECT('颜色', '星云紫', '存储', '256G'), 999.00, 25, 1),
(5, 2, '曜石黑 512G', 'https://picsum.photos/seed/phone-black-512/400/400', JSON_OBJECT('颜色', '曜石黑', '存储', '512G'), 1199.00, 15, 1),
-- 简约台灯
(6, 3, '标准版',       'https://picsum.photos/seed/lamp-standard/400/400', JSON_OBJECT('版本', '标准版'), 79.00, 200, 1),
(7, 3, 'Pro版',        'https://picsum.photos/seed/lamp-pro/400/400',      JSON_OBJECT('版本', 'Pro版'),  129.00, 100, 1);

-- ==================== 购物车示例 ====================
INSERT INTO cart_item (id, user_id, product_id, sku_id, quantity, selected) VALUES
(1, 2, 1, 1, 1, 1);

-- ==================== 订单示例 ====================
INSERT INTO mall_order (id, order_no, user_id, address_id, total_amount, pay_amount, status) VALUES
(1, 'SM202606020001', 2, 1, 299.00, 299.00, 'PENDING_PAYMENT');

INSERT INTO order_item (id, order_id, product_id, sku_id, product_name, sku_name, product_price, quantity) VALUES
(1, 1, 1, 1, 'AI 智能音箱', '星空黑', 299.00, 1);

INSERT INTO payment_record (id, order_id, payment_no, channel, amount, status) VALUES
(1, 1, 'PAY202606020001', 'ALIPAY_SANDBOX', 299.00, 'UNPAID');

-- ==================== 评价示例 ====================
INSERT INTO product_review (id, user_id, product_id, order_id, rating, content) VALUES
(1, 2, 1, 1, 5, '音质很棒，AI语音识别很准确，推荐购买！');

-- ==================== 优惠券 ====================
INSERT INTO coupon_info (id, coupon_name, coupon_type, condition_amount, amount, total_num, receive_num, per_limit, start_time, expire_time, status) VALUES
(1, '新人专享券',   1, 100.00, 20.00, 500, 1, 1, '2026-06-01 00:00:00', '2026-12-31 23:59:59', 1),
(2, '满200减50',    1, 200.00, 50.00, 200, 0, 1, '2026-06-01 00:00:00', '2026-09-30 23:59:59', 1),
(3, '满500减120',   1, 500.00, 120.00, 100, 0, 1, '2026-06-01 00:00:00', '2026-08-31 23:59:59', 1),
(4, '618大促券',    1, 300.00, 80.00, 300, 0, 2, '2026-06-15 00:00:00', '2026-06-20 23:59:59', 1),
(5, '限时秒杀券',   1,  50.00, 10.00, 1000, 0, 3, '2026-06-01 00:00:00', '2026-07-01 23:59:59', 1);

-- customer 已领取一张新人券
INSERT INTO user_coupon (id, user_id, coupon_id, status) VALUES
(1, 2, 1, 0);
