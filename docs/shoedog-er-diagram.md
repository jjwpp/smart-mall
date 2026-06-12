# 「鞋狗」shopping乐园 — 概念 E-R 图

概念 E-R 图只表达业务实体、实体之间的联系和联系基数，不展开具体字段。

```mermaid
flowchart LR
    %% ===== 实体 =====
    User["用户"]
    Address["收货地址"]
    Shop["商家店铺"]
    ShopStaff["店铺员工"]
    Category["商品分类"]
    Product["商品"]
    ProductImage["商品图片"]
    ProductSku["商品SKU"]
    Cart["购物车"]
    Order["订单"]
    OrderItem["订单项"]
    Payment["支付"]
    Logistics["物流"]
    Review["商品评价"]
    Favorite["商品收藏"]
    AfterSale["售后服务"]
    Ticket["客服工单"]
    Message["客服消息"]
    IdleProduct["闲置商品"]
    CouponTemplate["优惠券模板"]
    UserCoupon["用户优惠券"]
    Welfare["福利记录"]
    Post["社区帖子"]
    Comment["社区评论"]
    Like["社区点赞"]
    SystemLog["系统日志"]
    DataSnapshot["数据快照"]

    %% ===== 联系 =====
    R1{"拥有"}
    R2{"加入"}
    R3{"创建"}
    R4{"发起"}
    R5{"发表"}
    R6{"收藏"}
    R7{"申请"}
    R8{"提交"}
    R9{"发布"}
    R10{"领取"}
    R11{"获得"}
    R12{"评论"}
    R13{"点赞"}
    R14{"开设"}

    R15{"管理"}
    R16{"销售"}
    R17{"承接"}
    R18{"创建"}
    R19{"处理"}

    R20{"父子层级"}
    R21{"归类"}

    R22{"展示"}
    R23{"拥有"}
    R24{"生成"}
    R25{"获得评价"}
    R26{"被收藏"}

    R27{"包含"}
    R28{"对应"}
    R29{"产生"}
    R30{"来源"}
    R31{"沟通"}
    R32{"发放"}
    R33{"使用"}
    R34{"包含"}
    R35{"获得点赞"}

    %% ===== 用户体系 =====
    User -- "1" --> R1
    R1 -- "N" --> Address

    User -- "1" --> R2
    R2 -- "N" --> Cart

    User -- "1" --> R3
    R3 -- "N" --> Order

    User -- "1" --> R4
    R4 -- "N" --> Payment

    User -- "1" --> R5
    R5 -- "N" --> Review

    User -- "1" --> R6
    R6 -- "N" --> Favorite

    User -- "1" --> R7
    R7 -- "N" --> AfterSale

    User -- "1" --> R8
    R8 -- "N" --> Ticket

    User -- "1" --> R9
    R9 -- "N" --> IdleProduct

    User -- "1" --> R10
    R10 -- "N" --> UserCoupon

    User -- "1" --> R11
    R11 -- "N" --> Welfare

    User -- "1" --> R9
    R9 -- "N" --> Post

    User -- "1" --> R12
    R12 -- "N" --> Comment

    User -- "1" --> R13
    R13 -- "N" --> Like

    User -- "1" --> R14
    R14 -- "N" --> Shop

    %% ===== 店铺体系 =====
    Shop -- "1" --> R15
    R15 -- "N" --> ShopStaff

    Shop -- "1" --> R16
    R16 -- "N" --> Product

    Shop -- "1" --> R17
    R17 -- "N" --> Order

    Shop -- "1" --> R18
    R18 -- "N" --> CouponTemplate

    Shop -- "1" --> R19
    R19 -- "N" --> Ticket

    %% ===== 商品体系 =====
    Category -- "1" --> R20
    R20 -- "N" --> Category

    Category -- "1" --> R21
    R21 -- "N" --> Product

    Category -- "1" --> R21
    R21 -- "N" --> IdleProduct

    Product -- "1" --> R22
    R22 -- "N" --> ProductImage

    Product -- "1" --> R23
    R23 -- "N" --> ProductSku

    Product -- "1" --> R2
    R2 -- "N" --> Cart

    Product -- "1" --> R24
    R24 -- "N" --> OrderItem

    Product -- "1" --> R25
    R25 -- "N" --> Review

    Product -- "1" --> R26
    R26 -- "N" --> Favorite

    %% ===== 交易体系 =====
    Order -- "1" --> R27
    R27 -- "N" --> OrderItem

    Order -- "1" --> R4
    R4 -- "N" --> Payment

    Order -- "1" --> R28
    R28 -- "1" --> Logistics

    Order -- "1" --> R29
    R29 -- "N" --> AfterSale

    Order -- "1" --> R30
    R30 -- "N" --> Review

    %% ===== 客服与营销 =====
    Ticket -- "1" --> R31
    R31 -- "N" --> Message

    CouponTemplate -- "1" --> R32
    R32 -- "N" --> UserCoupon

    UserCoupon -- "N" --> R33
    R33 -- "1" --> Order

    %% ===== 社区 =====
    Post -- "1" --> R34
    R34 -- "N" --> Comment

    Post -- "1" --> R35
    R35 -- "N" --> Like

    %% ===== 系统支撑 =====
    SystemLog
    DataSnapshot

    %% ===== 样式 =====
    classDef entity fill:#ffffff,stroke:#333333,color:#111111,rx:0,ry:0;
    classDef relation fill:#ffffff,stroke:#333333,color:#111111;
    class User,Address,Shop,ShopStaff,Category,Product,ProductImage,ProductSku,Cart,Order,OrderItem,Payment,Logistics,Review,Favorite,AfterSale,Ticket,Message,IdleProduct,CouponTemplate,UserCoupon,Welfare,Post,Comment,Like,SystemLog,DataSnapshot entity;
    class R1,R2,R3,R4,R5,R6,R7,R8,R9,R10,R11,R12,R13,R14,R15,R16,R17,R18,R19,R20,R21,R22,R23,R24,R25,R26,R27,R28,R29,R30,R31,R32,R33,R34,R35 relation;
```

## 实体清单

| 域 | 实体 |
| --- | --- |
| 用户体系 | 用户、收货地址 |
| 店铺体系 | 商家店铺、店铺员工 |
| 商品体系 | 商品分类、商品、商品图片、商品SKU |
| 购物车 | 购物车 |
| 交易体系 | 订单、订单项、支付、物流 |
| 评价收藏 | 商品评价、商品收藏 |
| 售后服务 | 售后服务 |
| 客服 | 客服工单、客服消息 |
| 闲置交易 | 闲置商品 |
| 营销 | 优惠券模板、用户优惠券、福利记录 |
| 玩家社区 | 社区帖子、社区评论、社区点赞 |
| 系统支撑 | 系统日志、数据快照 |
