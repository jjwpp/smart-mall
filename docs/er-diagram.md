# 商城系统 ER 图

## 概念 ER 图

该图参考课程常见 ER 图画法：矩形表示实体，菱形表示联系，连线上的 `1`、`n` 表示实体之间的一对一、一对多关系。

```mermaid
flowchart LR
    User[用户<br/>User]
    Role[角色<br/>Role]
    UserRole[用户角色<br/>UserRole]
    Address[收货地址<br/>Address]
    Category[商品分类<br/>Category]
    Product[商品<br/>Product]
    ProductSku[商品SKU<br/>ProductSku]
    Cart[购物车记录<br/>CartItem]
    Order[订单<br/>Order]
    OrderItem[订单详情<br/>OrderItem]
    Payment[支付记录<br/>Payment]
    Review[商品评价<br/>Review]

    R1{分配}
    R2{绑定}
    R3{拥有}
    R4{归属}
    R5{包含}
    R6{加入}
    R7{选择}
    R8{创建}
    R9{使用}
    R10{包含}
    R11{对应}
    R12{支付}
    R13{发表}
    R14{评价来源}
    R15{被评价}

    User -- "1" --> R1
    R1 -- "n" --> UserRole
    Role -- "1" --> R2
    R2 -- "n" --> UserRole

    User -- "1" --> R3
    R3 -- "n" --> Address

    Category -- "1" --> R4
    R4 -- "n" --> Product

    Product -- "1" --> R5
    R5 -- "n" --> ProductSku

    User -- "1" --> R6
    Product -- "1" --> R6
    ProductSku -- "1" --> R7
    R6 -- "n" --> Cart
    R7 -- "n" --> Cart

    User -- "1" --> R8
    R8 -- "n" --> Order

    Address -- "1" --> R9
    R9 -- "n" --> Order

    Order -- "1" --> R10
    R10 -- "n" --> OrderItem

    Product -- "1" --> R11
    ProductSku -- "1" --> R11
    R11 -- "n" --> OrderItem

    Order -- "1" --> R12
    R12 -- "n" --> Payment

    User -- "1" --> R13
    R13 -- "n" --> Review

    Order -- "1" --> R14
    R14 -- "n" --> Review

    Product -- "1" --> R15
    R15 -- "n" --> Review
```

## 数据库表 ER 图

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
        BIGINT user_id FK
        BIGINT role_id FK
        DATETIME created_at
        DATETIME updated_at
    }

    USER_ADDRESS {
        BIGINT id PK
        BIGINT user_id FK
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
        BIGINT category_id FK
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
        BIGINT product_id FK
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
        BIGINT user_id FK
        BIGINT product_id FK
        BIGINT sku_id FK
        INT quantity
        TINYINT selected
        DATETIME created_at
        DATETIME updated_at
    }

    MALL_ORDER {
        BIGINT id PK
        VARCHAR order_no UK
        BIGINT user_id FK
        BIGINT address_id FK
        DECIMAL total_amount
        DECIMAL pay_amount
        VARCHAR status
        DATETIME created_at
        DATETIME updated_at
    }

    ORDER_ITEM {
        BIGINT id PK
        BIGINT order_id FK
        BIGINT product_id FK
        BIGINT sku_id FK
        VARCHAR product_name
        VARCHAR sku_name
        DECIMAL product_price
        INT quantity
        DATETIME created_at
        DATETIME updated_at
    }

    PAYMENT_RECORD {
        BIGINT id PK
        BIGINT order_id FK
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
        BIGINT user_id FK
        BIGINT product_id FK
        BIGINT order_id FK
        INT rating
        VARCHAR content
        DATETIME created_at
        DATETIME updated_at
    }

    SYS_USER ||--o{ SYS_USER_ROLE : "绑定"
    SYS_ROLE ||--o{ SYS_USER_ROLE : "分配"
    SYS_USER ||--o{ USER_ADDRESS : "拥有"
    SYS_USER ||--o{ CART_ITEM : "加入"
    SYS_USER ||--o{ MALL_ORDER : "创建"
    SYS_USER ||--o{ PRODUCT_REVIEW : "发表"
    PRODUCT_CATEGORY ||--o{ PRODUCT : "包含"
    PRODUCT ||--o{ PRODUCT_SKU : "拥有"
    PRODUCT ||--o{ CART_ITEM : "加入购物车"
    PRODUCT_SKU ||--o{ CART_ITEM : "选择规格"
    USER_ADDRESS ||--o{ MALL_ORDER : "用于收货"
    MALL_ORDER ||--o{ ORDER_ITEM : "包含"
    PRODUCT ||--o{ ORDER_ITEM : "商品快照"
    PRODUCT_SKU ||--o{ ORDER_ITEM : "规格快照"
    MALL_ORDER ||--o{ PAYMENT_RECORD : "支付"
    MALL_ORDER ||--o{ PRODUCT_REVIEW : "评价来源"
    PRODUCT ||--o{ PRODUCT_REVIEW : "获得评价"
```
