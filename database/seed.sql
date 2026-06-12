USE smart_mall;

INSERT INTO sys_user (id, username, password, nickname, phone, email, status) VALUES
(1, 'admin', '$2a$10$example_admin_password_hash', '系统管理员', '13800000000', 'admin@smartmall.local', 1),
(2, 'customer', '$2a$10$example_customer_password_hash', '商城用户', '13900000000', 'customer@smartmall.local', 1);

INSERT INTO sys_role (id, role_code, role_name) VALUES
(1, 'ADMIN', '管理员'),
(2, 'CUSTOMER', '普通用户');

INSERT INTO sys_user_role (user_id, role_id) VALUES
(1, 1),
(2, 2);

INSERT INTO user_address (
    id, user_id, receiver_name, receiver_phone, province, city, district, detail, is_default
) VALUES
(1, 2, '张三', '13900000000', '广东省', '广州市', '天河区', '智慧商城实训基地1号楼', 1);

INSERT INTO product_category (id, parent_id, name, sort_order, status) VALUES
(1, 0, '智能数码', 1, 1),
(2, 0, '生活百货', 2, 1);

INSERT INTO product (
    id, category_id, name, subtitle, description, cover_url, price, stock, sales, status
) VALUES
(1, 1, 'AI智能购物示例商品', '用于项目联调的默认商品', '这是一件用于商城实训项目演示的示例商品。', '/images/demo-product.png', 99.00, 100, 0, 1);

INSERT INTO product_sku (id, product_id, sku_name, specs, price, stock, status) VALUES
(1, 1, '黑色 标准版', JSON_OBJECT('颜色', '黑色', '版本', '标准版'), 99.00, 60, 1),
(2, 1, '白色 标准版', JSON_OBJECT('颜色', '白色', '版本', '标准版'), 99.00, 40, 1);

INSERT INTO cart_item (id, user_id, product_id, sku_id, quantity, selected) VALUES
(1, 2, 1, 1, 1, 1);

INSERT INTO mall_order (id, order_no, user_id, address_id, total_amount, pay_amount, status) VALUES
(1, 'SM202606020001', 2, 1, 99.00, 99.00, 'PENDING_PAYMENT');

INSERT INTO order_item (
    id, order_id, product_id, sku_id, product_name, sku_name, product_price, quantity
) VALUES
(1, 1, 1, 1, 'AI智能购物示例商品', '黑色 标准版', 99.00, 1);

INSERT INTO payment_record (id, order_id, payment_no, channel, amount, status) VALUES
(1, 1, 'PAY202606020001', 'ALIPAY_SANDBOX', 99.00, 'UNPAID');

INSERT INTO product_review (id, user_id, product_id, order_id, rating, content) VALUES
(1, 2, 1, 1, 5, '示例评价：商品展示清晰，适合实训演示。');

INSERT INTO after_sale (id, after_sale_no, user_id, order_id, type, reason, refund_amount, status) VALUES
(1, 'AS202606020001', 2, 1, 'RETURN_REFUND', '商品与描述不符，申请退货退款', 99.00, 'PENDING_REVIEW');
