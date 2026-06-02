# Smart Mall Backend

AI智能购物商城系统后端项目，当前采用简化微服务结构：保留清晰业务边界，但避免服务拆分过细，便于实训开发、联调和答辩说明。

## 项目结构

```text
smart-mall/
├─ smart-mall-common/           公共响应、异常处理、通用配置
├─ smart-mall-system-service/   系统服务：认证、用户、后台管理，端口 8201
├─ smart-mall-product-service/  商品服务：分类、商品、SKU、评价，端口 8202
├─ smart-mall-trade-service/    交易服务：购物车、订单、支付，端口 8203
├─ database/                    建表与初始化脚本
└─ docs/                        架构、接口、开发计划文档
```

## 为什么这样合并

- `auth-service`、`user-service`、`admin-service` 合并为 `system-service`，它们都围绕账号、角色和后台管理。
- `order-service` 合并为 `trade-service`，同时承接购物车、订单和支付。
- `gateway` 暂时移除，当前服务少，直接访问各服务即可；后续需要统一入口时再加。
- `ai-service` 暂时移除，当前数据库和核心功能没有落 AI 表；后续做智能咨询时再单独拆出。

## 构建

```bash
mvn clean package
```

## 单服务启动

```bash
mvn -pl smart-mall-system-service spring-boot:run
mvn -pl smart-mall-product-service spring-boot:run
mvn -pl smart-mall-trade-service spring-boot:run
```

## 初始接口

- `GET http://localhost:8201/api/auth/health`
- `POST http://localhost:8201/api/auth/login`
- `GET http://localhost:8201/api/users/health`
- `GET http://localhost:8201/api/admin/health`
- `GET http://localhost:8202/api/products/health`
- `GET http://localhost:8202/api/products`
- `GET http://localhost:8203/api/cart/health`
- `GET http://localhost:8203/api/orders/health`
- `GET http://localhost:8203/api/payments/health`

