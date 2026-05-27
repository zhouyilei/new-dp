# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## Project Overview

黑马点评魔改版 — 基于 Spring Boot 3.1.12 的点评/秒杀系统，引入 Kafka 异步解耦、滑动窗口限流、容器化部署。单体架构，分层为 Controller → Service (interface + impl) → Mapper (MyBatis-Plus)。

## Build & Run Commands

```bash
# 构建
mvn clean package

# 运行测试
mvn test

# 启动后端（端口 8081）
mvn spring-boot:run

# 启动中间件（MySQL 3306, Redis 6379, Kafka 9092, Kafka-UI 8083）
docker-compose up -d

# 导入数据库
# 执行 src/main/resources/db/hmdp.sql

# 启动前端 Nginx（端口 8080）
# nginx -c nginx/conf/nginx.conf
```

## Tech Stack

- **Java 17** / Spring Boot 3.1.12 / MyBatis-Plus 3.5.6
- **MySQL 8.0** / **Redis 7** (Lettuce) / **Redisson 3.25.0** / **Kafka 3.7.0** (KRaft)
- **Hutool 5.8.22** / **Lombok 1.18.34** / AspectJ

## Architecture

### 分层结构
- `controller/` — 5 个 REST 控制器（Shop, ShopType, User, Voucher, VoucherOrder）
- `service/` + `service/impl/` — 业务逻辑，实现类继承 `ServiceImpl<Mapper, Entity>`
- `mapper/` — MyBatis-Plus Mapper 接口，入口类 `@MapperScan("com.hmdp.mapper")`
- `entity/` — 实体类，映射 MySQL 表
- `dto/` — `Result`（统一响应）、`LoginFormDTO`、`UserDTO`
- `config/` — MVC 拦截器、Kafka topic、Redisson 客户端、全局异常处理
- `consumer/` — Kafka 消费者（秒杀订单落库）

### 核心设计模式
- **拦截器链**：`RefreshTokenInterceptor`(order=0, 全路径刷新 Token TTL) → `LoginInterceptor`(order=1, 排除公开接口)
- **缓存模板**：`CacheClient` 提供三种缓存策略 — 空值防穿透、互斥锁防击穿、逻辑过期
- **分布式锁**：`SimpleRedisLock`（Redis SETNX + Lua 安全释放）/ Redisson 可重入锁
- **秒杀流程**：`seckill.lua` 原子扣库存+一人一单 → Kafka 异步发单 → `SeckillOrderConsumer` 消费落库
- **对账补发**：`@Scheduled` 每分钟对比 Redis 订单集合与 MySQL，补发缺失订单到 Kafka
- **限流**：`@RateLimiter` 注解 + AOP 切面 + `limiter.lua`（Redis ZSet 滑动窗口），支持 METHOD/IP/USER 维度
- **ID 生成**：`RedisIdWorker` — 时间戳 + Redis 原子计数器，位移生成 64 位唯一 ID

### Lua 脚本
- `seckill.lua` — 秒杀库存扣减 + 一人一单（返回 0=成功, 1=库存不足, 2=重复下单）
- `unlock.lua` — 分布式锁安全释放（先比较值再删除）
- `limiter.lua` — 滑动窗口限流（ZREMRANGEBYSCORE → ZCARD → ZADD）

## Key Configuration

- **应用端口**：8081（后端）、8083（Kafka-UI）
- **数据库**：`localhost:3306/hmdp`，凭据通过 `MYSQL_USERNAME`/`MYSQL_PASSWORD` 环境变量配置
- **Redis**：`localhost:6379`，密码通过 `REDIS_PASSWORD` 环境变量配置
- **Kafka**：`localhost:9092`，topic `seckill-order`（3 分区），消费者组 `seckill-order-group`

## Spring Boot 启用注解

`HmDianPingApplication` 上的关键注解：
- `@EnableAspectJAutoProxy(exposeProxy = true)` — AOP + 允许 `AopContext.currentProxy()` 自调用
- `@EnableScheduling` — 启用 `@Scheduled` 定时任务（对账补发）
- `@EnableKafka` — Spring Boot 3.x 必须显式开启 `@KafkaListener`
