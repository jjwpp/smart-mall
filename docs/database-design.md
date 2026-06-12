# 商城系统数据库表结构设计

## 1. 设计说明

本数据库基于 MySQL 设计，库名为 `smart_mall`，字符集使用 `utf8mb4`，排序规则使用 `utf8mb4_unicode_ci`。数据库围绕商城核心业务展开，覆盖用户、权限、地址、商品、购物车、订单、支付和评价等功能。

当前表结构以 `database/schema.sql` 为准。

## 2. 数据表总览

| 表名 | 中文名称 | 主要用途 |
| --- | --- | --- |
| `sys_user` | 用户账号表 | 存储管理员和普通用户账号信息 |
| `sys_role` | 角色表 | 存储系统角色，如管理员、普通用户 |
| `sys_user_role` | 用户角色关联表 | 维护用户与角色的多对多关系 |
| `user_address` | 用户收货地址表 | 存储用户收货人、手机号和详细地址 |
| `product_category` | 商品分类表 | 存储商品分类和父子分类关系 |
| `product` | 商品主表 | 存储商品基础信息、价格、库存、销量和状态 |
| `product_sku` | 商品 SKU 表 | 存储商品规格、SKU 价格和 SKU 库存 |
| `cart_item` | 购物车表 | 存储用户加入购物车的商品和数量 |
| `mall_order` | 订单主表 | 存储订单号、用户、收货地址、金额和订单状态 |
| `order_item` | 订单详情表 | 存储订单中的商品快照和购买数量 |
| `payment_record` | 支付记录表 | 存储订单支付流水、支付渠道、金额和状态 |
| `product_review` | 商品评价表 | 存储用户对商品订单的评分和评价内容 |

## 3. 核心表结构

### 3.1 用户与权限

#### `sys_user`

| 字段 | 类型 | 约束 | 说明 |
| --- | --- | --- | --- |
| `id` | `BIGINT` | 主键，自增 | 用户 ID |
| `username` | `VARCHAR(64)` | 非空，唯一 | 用户名 |
| `password` | `VARCHAR(255)` | 非空 | 加密后的密码 |
| `nickname` | `VARCHAR(64)` | 非空 | 昵称 |
| `phone` | `VARCHAR(32)` | 唯一 | 手机号 |
| `email` | `VARCHAR(128)` | 唯一 | 邮箱 |
| `status` | `TINYINT` | 非空，默认 1 | 状态，1 启用，0 禁用 |
| `created_at` | `DATETIME` | 非空，默认当前时间 | 创建时间 |
| `updated_at` | `DATETIME` | 非空，自动更新 | 更新时间 |

索引：`idx_sys_user_phone`、`idx_sys_user_email`。

#### `sys_role`

| 字段 | 类型 | 约束 | 说明 |
| --- | --- | --- | --- |
| `id` | `BIGINT` | 主键，自增 | 角色 ID |
| `role_code` | `VARCHAR(64)` | 非空，唯一 | 角色编码 |
| `role_name` | `VARCHAR(64)` | 非空 | 角色名称 |
| `created_at` | `DATETIME` | 非空，默认当前时间 | 创建时间 |
| `updated_at` | `DATETIME` | 非空，自动更新 | 更新时间 |

#### `sys_user_role`

| 字段 | 类型 | 约束 | 说明 |
| --- | --- | --- | --- |
| `id` | `BIGINT` | 主键，自增 | 关联 ID |
| `user_id` | `BIGINT` | 非空 | 用户 ID |
| `role_id` | `BIGINT` | 非空 | 角色 ID |
| `created_at` | `DATETIME` | 非空，默认当前时间 | 创建时间 |
| `updated_at` | `DATETIME` | 非空，自动更新 | 更新时间 |

约束与索引：`uk_user_role(user_id, role_id)` 保证同一用户不会重复绑定同一角色；`idx_user_role_user_id`、`idx_user_role_role_id` 用于关联查询。

### 3.2 地址

#### `user_address`

| 字段 | 类型 | 约束 | 说明 |
| --- | --- | --- | --- |
| `id` | `BIGINT` | 主键，自增 | 地址 ID |
| `user_id` | `BIGINT` | 非空 | 用户 ID |
| `receiver_name` | `VARCHAR(64)` | 非空 | 收货人 |
| `receiver_phone` | `VARCHAR(32)` | 非空 | 收货手机号 |
| `province` | `VARCHAR(64)` | 非空 | 省份 |
| `city` | `VARCHAR(64)` | 非空 | 城市 |
| `district` | `VARCHAR(64)` | 非空 | 区县 |
| `detail` | `VARCHAR(255)` | 非空 | 详细地址 |
| `is_default` | `TINYINT` | 非空，默认 0 | 是否默认地址，1 是，0 否 |
| `created_at` | `DATETIME` | 非空，默认当前时间 | 创建时间 |
| `updated_at` | `DATETIME` | 非空，自动更新 | 更新时间 |

索引：`idx_user_address_user_id`。

### 3.3 商品

#### `product_category`

| 字段 | 类型 | 约束 | 说明 |
| --- | --- | --- | --- |
| `id` | `BIGINT` | 主键，自增 | 分类 ID |
| `parent_id` | `BIGINT` | 非空，默认 0 | 父分类 ID，0 表示一级分类 |
| `name` | `VARCHAR(128)` | 非空 | 分类名称 |
| `sort_order` | `INT` | 非空，默认 0 | 排序值 |
| `status` | `TINYINT` | 非空，默认 1 | 状态，1 启用，0 禁用 |
| `created_at` | `DATETIME` | 非空，默认当前时间 | 创建时间 |
| `updated_at` | `DATETIME` | 非空，自动更新 | 更新时间 |

索引：`idx_product_category_parent_id`。

#### `product`

| 字段 | 类型 | 约束 | 说明 |
| --- | --- | --- | --- |
| `id` | `BIGINT` | 主键，自增 | 商品 ID |
| `category_id` | `BIGINT` | 非空 | 分类 ID |
| `name` | `VARCHAR(255)` | 非空 | 商品名称 |
| `subtitle` | `VARCHAR(255)` | 可空 | 商品副标题 |
| `description` | `TEXT` | 可空 | 商品详情 |
| `cover_url` | `VARCHAR(500)` | 可空 | 封面图 URL |
| `price` | `DECIMAL(10,2)` | 非空 | 默认售价 |
| `stock` | `INT` | 非空，默认 0 | 总库存 |
| `sales` | `INT` | 非空，默认 0 | 销量 |
| `status` | `TINYINT` | 非空，默认 1 | 状态，1 上架，0 下架 |
| `created_at` | `DATETIME` | 非空，默认当前时间 | 创建时间 |
| `updated_at` | `DATETIME` | 非空，自动更新 | 更新时间 |

索引：`idx_product_category_id`、`idx_product_status`。

#### `product_sku`

| 字段 | 类型 | 约束 | 说明 |
| --- | --- | --- | --- |
| `id` | `BIGINT` | 主键，自增 | SKU ID |
| `product_id` | `BIGINT` | 非空 | 商品 ID |
| `sku_name` | `VARCHAR(128)` | 非空 | SKU 名称 |
| `specs` | `JSON` | 可空 | 规格组合，如颜色、尺寸 |
| `price` | `DECIMAL(10,2)` | 非空 | SKU 价格 |
| `stock` | `INT` | 非空，默认 0 | SKU 库存 |
| `status` | `TINYINT` | 非空，默认 1 | 状态，1 启用，0 禁用 |
| `created_at` | `DATETIME` | 非空，默认当前时间 | 创建时间 |
| `updated_at` | `DATETIME` | 非空，自动更新 | 更新时间 |

索引：`idx_product_sku_product_id`。

### 3.4 购物车、订单、支付与评价

#### `cart_item`

| 字段 | 类型 | 约束 | 说明 |
| --- | --- | --- | --- |
| `id` | `BIGINT` | 主键，自增 | 购物车项 ID |
| `user_id` | `BIGINT` | 非空 | 用户 ID |
| `product_id` | `BIGINT` | 非空 | 商品 ID |
| `sku_id` | `BIGINT` | 可空 | SKU ID |
| `quantity` | `INT` | 非空，默认 1 | 购买数量 |
| `selected` | `TINYINT` | 非空，默认 1 | 是否选中，1 是，0 否 |
| `created_at` | `DATETIME` | 非空，默认当前时间 | 创建时间 |
| `updated_at` | `DATETIME` | 非空，自动更新 | 更新时间 |

约束与索引：`uk_cart_user_sku(user_id, sku_id)`、`idx_cart_item_user_id`。

#### `mall_order`

| 字段 | 类型 | 约束 | 说明 |
| --- | --- | --- | --- |
| `id` | `BIGINT` | 主键，自增 | 订单 ID |
| `order_no` | `VARCHAR(64)` | 非空，唯一 | 订单号 |
| `user_id` | `BIGINT` | 非空 | 用户 ID |
| `address_id` | `BIGINT` | 非空 | 收货地址 ID |
| `total_amount` | `DECIMAL(10,2)` | 非空 | 订单总金额 |
| `pay_amount` | `DECIMAL(10,2)` | 非空 | 应付金额 |
| `status` | `VARCHAR(32)` | 非空，默认 `PENDING_PAYMENT` | 订单状态 |
| `created_at` | `DATETIME` | 非空，默认当前时间 | 创建时间 |
| `updated_at` | `DATETIME` | 非空，自动更新 | 更新时间 |

索引：`idx_mall_order_user_id`、`idx_mall_order_status`。

#### `order_item`

| 字段 | 类型 | 约束 | 说明 |
| --- | --- | --- | --- |
| `id` | `BIGINT` | 主键，自增 | 订单详情 ID |
| `order_id` | `BIGINT` | 非空 | 订单 ID |
| `product_id` | `BIGINT` | 非空 | 商品 ID |
| `sku_id` | `BIGINT` | 可空 | SKU ID |
| `product_name` | `VARCHAR(255)` | 非空 | 下单时商品名称快照 |
| `sku_name` | `VARCHAR(128)` | 可空 | 下单时 SKU 名称快照 |
| `product_price` | `DECIMAL(10,2)` | 非空 | 下单时商品单价 |
| `quantity` | `INT` | 非空 | 购买数量 |
| `created_at` | `DATETIME` | 非空，默认当前时间 | 创建时间 |
| `updated_at` | `DATETIME` | 非空，自动更新 | 更新时间 |

索引：`idx_order_item_order_id`、`idx_order_item_product_id`。

#### `payment_record`

| 字段 | 类型 | 约束 | 说明 |
| --- | --- | --- | --- |
| `id` | `BIGINT` | 主键，自增 | 支付记录 ID |
| `order_id` | `BIGINT` | 非空 | 订单 ID |
| `payment_no` | `VARCHAR(64)` | 非空，唯一 | 支付流水号 |
| `channel` | `VARCHAR(32)` | 非空，默认 `ALIPAY_SANDBOX` | 支付渠道 |
| `amount` | `DECIMAL(10,2)` | 非空 | 支付金额 |
| `status` | `VARCHAR(32)` | 非空，默认 `UNPAID` | 支付状态 |
| `paid_at` | `DATETIME` | 可空 | 支付完成时间 |
| `created_at` | `DATETIME` | 非空，默认当前时间 | 创建时间 |
| `updated_at` | `DATETIME` | 非空，自动更新 | 更新时间 |

索引：`idx_payment_record_order_id`、`idx_payment_record_status`。

#### `product_review`

| 字段 | 类型 | 约束 | 说明 |
| --- | --- | --- | --- |
| `id` | `BIGINT` | 主键，自增 | 评价 ID |
| `user_id` | `BIGINT` | 非空 | 用户 ID |
| `product_id` | `BIGINT` | 非空 | 商品 ID |
| `order_id` | `BIGINT` | 非空 | 订单 ID |
| `rating` | `INT` | 非空 | 评分，1-5 |
| `content` | `VARCHAR(1000)` | 可空 | 评价内容 |
| `created_at` | `DATETIME` | 非空，默认当前时间 | 创建时间 |
| `updated_at` | `DATETIME` | 非空，自动更新 | 更新时间 |

索引：`idx_product_review_product_id`、`idx_product_review_user_id`。

## 4. 表关系说明

| 关系 | 说明 |
| --- | --- |
| `sys_user` 与 `sys_role` | 通过 `sys_user_role` 建立多对多关系 |
| `sys_user` 与 `user_address` | 一个用户可以维护多个收货地址 |
| `product_category` 与 `product` | 一个分类下可以有多个商品 |
| `product` 与 `product_sku` | 一个商品可以有多个 SKU |
| `sys_user` 与 `cart_item` | 一个用户可以有多个购物车项 |
| `sys_user` 与 `mall_order` | 一个用户可以创建多个订单 |
| `mall_order` 与 `order_item` | 一个订单包含多个订单详情 |
| `mall_order` 与 `payment_record` | 一个订单可以关联支付记录 |
| `sys_user`、`product`、`mall_order` 与 `product_review` | 评价由用户针对订单中的商品产生 |

## 5. ER 图

```mermaid
erDiagram
    SYS_USER {
        BIGINT id PK
        VARCHAR username UK
        VARCHAR password
        VARCHAR nickname
        VARCHAR phone UK
        VARCHAR email UK
        TINYINT status
        DATETIME created_at
        DATETIME updated_at
    }

    SYS_ROLE {
        BIGINT id PK
        VARCHAR role_code UK
        VARCHAR role_name
        DATETIME created_at
        DATETIME updated_at
    }

    SYS_USER_ROLE {
        BIGINT id PK
        BIGINT user_id
        BIGINT role_id
        DATETIME created_at
        DATETIME updated_at
    }

    USER_ADDRESS {
        BIGINT id PK
        BIGINT user_id
        VARCHAR receiver_name
        VARCHAR receiver_phone
        VARCHAR province
        VARCHAR city
        VARCHAR district
        VARCHAR detail
        TINYINT is_default
        DATETIME created_at
        DATETIME updated_at
    }

    PRODUCT_CATEGORY {
        BIGINT id PK
        BIGINT parent_id
        VARCHAR name
        INT sort_order
        TINYINT status
        DATETIME created_at
        DATETIME updated_at
    }

    PRODUCT {
        BIGINT id PK
        BIGINT category_id
        VARCHAR name
        VARCHAR subtitle
        TEXT description
        VARCHAR cover_url
        DECIMAL price
        INT stock
        INT sales
        TINYINT status
        DATETIME created_at
        DATETIME updated_at
    }

    PRODUCT_SKU {
        BIGINT id PK
        BIGINT product_id
        VARCHAR sku_name
        JSON specs
        DECIMAL price
        INT stock
        TINYINT status
        DATETIME created_at
        DATETIME updated_at
    }

    CART_ITEM {
        BIGINT id PK
        BIGINT user_id
        BIGINT product_id
        BIGINT sku_id
        INT quantity
        TINYINT selected
        DATETIME created_at
        DATETIME updated_at
    }

    MALL_ORDER {
        BIGINT id PK
        VARCHAR order_no UK
        BIGINT user_id
        BIGINT address_id
        DECIMAL total_amount
        DECIMAL pay_amount
        VARCHAR status
        DATETIME created_at
        DATETIME updated_at
    }

    ORDER_ITEM {
        BIGINT id PK
        BIGINT order_id
        BIGINT product_id
        BIGINT sku_id
        VARCHAR product_name
        VARCHAR sku_name
        DECIMAL product_price
        INT quantity
        DATETIME created_at
        DATETIME updated_at
    }

    PAYMENT_RECORD {
        BIGINT id PK
        BIGINT order_id
        VARCHAR payment_no UK
        VARCHAR channel
        DECIMAL amount
        VARCHAR status
        DATETIME paid_at
        DATETIME created_at
        DATETIME updated_at
    }

    PRODUCT_REVIEW {
        BIGINT id PK
        BIGINT user_id
        BIGINT product_id
        BIGINT order_id
        INT rating
        VARCHAR content
        DATETIME created_at
        DATETIME updated_at
    }

    SYS_USER ||--o{ SYS_USER_ROLE : has
    SYS_ROLE ||--o{ SYS_USER_ROLE : grants
    SYS_USER ||--o{ USER_ADDRESS : owns
    SYS_USER ||--o{ CART_ITEM : adds
    SYS_USER ||--o{ MALL_ORDER : places
    SYS_USER ||--o{ PRODUCT_REVIEW : writes
    PRODUCT_CATEGORY ||--o{ PRODUCT : contains
    PRODUCT ||--o{ PRODUCT_SKU : has
    PRODUCT ||--o{ CART_ITEM : in_cart
    PRODUCT_SKU ||--o{ CART_ITEM : selected
    USER_ADDRESS ||--o{ MALL_ORDER : used_by
    MALL_ORDER ||--o{ ORDER_ITEM : includes
    PRODUCT ||--o{ ORDER_ITEM : snapshot
    PRODUCT_SKU ||--o{ ORDER_ITEM : snapshot
    MALL_ORDER ||--o{ PAYMENT_RECORD : pays
    MALL_ORDER ||--o{ PRODUCT_REVIEW : reviewed_by
    PRODUCT ||--o{ PRODUCT_REVIEW : receives
```

## 6. 设计特点

- 用户和角色通过中间表关联，便于后续扩展多角色权限。
- 商品主表与 SKU 表拆分，支持同一商品下的不同规格、价格和库存。
- 订单详情保存商品名称、SKU 名称和价格快照，避免商品信息变更影响历史订单。
- 支付记录独立建表，便于追踪支付流水、支付状态和支付完成时间。
- 评价表关联用户、商品和订单，保证评价可以追溯到具体购买记录。
