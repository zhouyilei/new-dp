# 拾味 · 本地生活服务平台 (newDP)

基于 Spring Boot 3.1.12 + Vue 3 的本地生活服务与高并发秒杀平台，涵盖缓存优化、原子秒杀、Kafka 异步削峰、超时关单、乐观锁防并发、缓存删除补偿、死信队列（DLT）与滑动窗口限流等核心工程实践。

## 技术栈

- **后端**：Java 17 / Spring Boot 3.1.12 / MyBatis-Plus 3.5.6 / Redisson 3.25.0 / Spring Kafka / Hutool 5.8.22 / Lombok
- **前端**：Vue 3 / Vite 5 / Pinia / Vue Router / Axios / 自定义 CSS Design System
- **中间件 & 运维**：MySQL 8.0 / Redis 7 / Kafka 3.7.0（3 节点 KRaft 集群）/ Kafka-UI / Docker Compose

## 核心架构与特性

### 1. 缓存优化与一致性
- **逻辑过期防击穿**：`CacheClient.queryWithLogicalExpire` 配合互斥锁（`unlock.lua` 原子校验持有者）+ double check + 异步线程池重建。
- **物理 TTL 兜底**：逻辑过期写入时同步设置更长的物理 TTL（默认 ≥ 24h）。
- **先更新 DB 后删缓存 + MQ 补偿**：`ShopServiceImpl.update` 在事务 `afterCommit()` 后删除缓存；若删除失败则投递 `cache-delete-retry`，由 `CacheDeleteConsumer` 执行有界退避重试（最多 5 次），超限转入死信队列 `cache-delete-retry-dlt`。

### 2. 秒杀与订单可靠性
- **防超卖 & 一人一单**：服务端先校验活动时间窗，再通过 `seckill.lua`（含空值保护）原子校验 Redis 库存与用户订单 Set；落库端结合细粒度 Redisson 锁（`lock:order:<userId>:<voucherId>`）与 MySQL 乐观锁（`stock > 0`）。
- **Kafka 异步削峰 & 手动 ACK**：`seckill-order`（3 分区 3 副本），消费端 `enable-auto-commit: false` + `manual_immediate` 手动提交；失败转入 `seckill-order-dlt` 死信队列。
- **在途防误判对账**：下单投递 Kafka 后写入 60s 在途标记（`seckill:inflight:<voucherId>:<userId>`），`reconcileOrders()` 定时任务在分布式锁保护下跳过在途请求，精准补发缺失订单。
- **超时未支付自动关闭**：`closeExpiredUnpaidOrders()`（分布式锁保护 + `idx_status_create_time` 复合索引）自动关闭超过 `15` 分钟未支付订单并幂等回滚 DB 与 Redis 库存。
- **支付 / 关单并发互斥**：`payOrder` 与 `closeOrder` 均通过乐观锁 `WHERE id = ? AND status = 1` 保证严格互斥。
- **64 位订单号精度安全**：`RedisIdWorker`（时间戳 + Redis 原子自增 + 1 天 TTL），HTTP JSON 统一序列化为字符串。

### 3. 滑动窗口限流
- 基于 Redis ZSet + `limiter.lua`（唯一请求 `memberId`，避免同毫秒并发冲突）+ AOP + `@RateLimiter` 注解。
- 支持 `METHOD`（全局/方法）、`USER`（基于 `UserHolder` 的用户隔离）、`IP` 三种维度，触发限流时由 `WebExceptionAdvice` 统一返回 **HTTP 429**。

## 启动方式

### 方式一：IDEA 开发模式（推荐）
1. 启动中间件与前端容器（默认不启动 `backend` 容器，释放 `8081`）：
   ```bash
   docker compose up -d
   ```
2. 在 IDEA 中运行 `com.newdp.NewDPApplication`（JDK 17+，无需额外环境变量）。

### 方式二：全 Docker 部署
```bash
docker compose --profile docker up -d --build
```

### 访问地址

| 服务 | 地址 | 说明 |
|------|------|------|
| 前端页面 | http://localhost:3002 | 发现、秒杀专场、个人签到、我的订单、商家工具 |
| 后端 API | http://localhost:8081 | Spring Boot REST 服务 |
| Kafka-UI | http://localhost:8083 | 3 节点 KRaft 集群管理界面 |
| MySQL | `localhost:3306` | 库 `newdp`（`root` / `1234`） |
| Redis | `localhost:6379` | 密码 `123321` |
| Kafka | `localhost:9092,9093,9094` | 宿主机 `EXTERNAL` 监听器（容器内走 `kafka-1/2/3:9092`） |

> 本地测试登录验证码保存在 Redis：`login:code:<phone>`，可通过 `docker exec -e REDISCLI_AUTH=123321 newDP-redis redis-cli GET login:code:13686869696` 获取。

## 测试与压测建议

```bash
# 运行单元测试（JUnit 5 + Mockito，不依赖外部服务）
mvn test
```

**推荐 JMeter 压测对比（用于简历量化指标）**：
1. 准备 500 个测试用户 Token（库中预置了 `tb_user` 1000+ 条用户数据）。
2. 使用 500 并发请求 `POST /voucher-order/seckill/12`（需临时调高或关闭 `@RateLimiter` 阈值后测秒杀链路本身）。
3. 对比改造前（同步事务直扣 DB）与改造后（Redis Lua + Kafka 异步）的 **QPS、平均 RT、P99、错误率与最终超卖数（应为 0）**。

## 环境变量

| 变量 | 默认值 | 说明 |
|------|--------|------|
| `MYSQL_HOST` / `MYSQL_PORT` | `localhost` / `3306` | MySQL 连接地址 |
| `MYSQL_USERNAME` / `MYSQL_PASSWORD` | `root` / `1234` | MySQL 凭据 |
| `REDIS_HOST` / `REDIS_PORT` | `localhost` / `6379` | Redis 连接地址 |
| `REDIS_PASSWORD` | `123321` | Redis 密码 |
| `KAFKA_BOOTSTRAP_SERVERS` | `localhost:9092,localhost:9093,localhost:9094` | Kafka 地址 |
| `ORDER_UNPAID_TIMEOUT_MINUTES` | `15` | 未支付订单自动关闭超时时间（分钟） |
