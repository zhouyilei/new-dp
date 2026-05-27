# 黑马点评魔改版

> 基于[黑马点评](https://www.bilibili.com/video/BV1cr4y1671t)教程项目进行深度改造，引入 Kafka 异步解耦、滑动窗口限流、容器化部署等生产级特性，将单体秒杀业务升级为 **Redis + Kafka 异步架构**。

## 技术栈

| 组件          | 版本    |
| ------------- | ------- |
| Java          | 17      |
| Spring Boot   | 3.1.12  |
| MySQL         | 8.0     |
| Redis         | 7       |
| Kafka         | 3.7.0   |
| Redisson      | 3.25.0  |
| MyBatis-Plus  | 3.5.6   |
| Nginx         | 1.18.0  |

## 快速启动

```bash
# 1. 启动中间件
docker-compose up -d

# 2. 导入数据库
# 执行 src/main/resources/db/hmdp.sql

# 3. 启动后端
mvn spring-boot run

# 4. 启动前端（nginx）
# 将 nginx/html 配置为 nginx 静态资源目录，启动 nginx 即可
```

| 服务      | 地址                       |
| --------- | -------------------------- |
| 后端 API  | http://localhost:8081      |
| Kafka-UI  | http://localhost:8083      |

## 魔改内容

### 1. Kafka 异步消息队列——秒杀下单解耦

原版秒杀在 Redis Lua 原子扣库存后直接同步写 MySQL，DB 一旦瓶颈，整个链路阻塞。

```
请求 → Lua 原子扣库存（Redis）
          ↓
   Kafka 异步发送订单
          ↓
   SeckillOrderConsumer 消费
          ↓
   MySQL 写入（Redisson 防重）
```

- 新增 `SeckillOrderConsumer` — `@KafkaListener` 消费 `seckill-order` topic，反序列化后落库，Redisson 分布式锁防止重复下单
- `VoucherOrderServiceImpl.seckillVoucher` — 扣库存成功后发送订单 JSON 到 Kafka，`whenComplete` 回调记录发送结果
- `KafkaConfig` — 声明 topic（3 分区），Spring Boot 自动接管消费者工厂配置

### 2. 对账补发——防止消息丢失

`@Scheduled(fixedDelay = 60000)` 每分钟对比 Redis `seckill:order:{voucherId}` 集合与 MySQL `tb_voucher_order` 表，发现缺失订单自动补发 Kafka。

### 3. 滑动窗口限流——Redis ZSet + Lua + AOP

基于 Redis ZSet 实现的滑动窗口限流器，通过自定义注解声明式使用。

| 文件                    | 职责                       |
| ----------------------- | -------------------------- |
| `@RateLimiter`          | 注解，配置窗口、限流数、维度 |
| `RateLimiterAspect`     | AOP 切面，前置拦截执行 Lua   |
| `limiter.lua`           | 滑动窗口脚本（ZREMRANGEBYSCORE → ZCARD → ZADD） |
| `RateLimitException`    | 限流异常，全局处理器统一拦截   |

支持三种维度：`METHOD`（全局限流）、`IP`、`USER`。

```java
@PostMapping("seckill/{id}")
@RateLimiter(
    key = "seckill:stock:12",
    window = 10,      // 10 秒窗口
    limit = 5,         // 最多 5 次
    message = "秒杀活动太火爆，请稍后再试"
)
public Result seckillVoucher(@PathVariable("id") Long voucherId) { ... }
```

### 4. Docker 容器化

`docker-compose.yml` 一键启动 MySQL、Redis、Kafka（KRaft 模式，无需 ZooKeeper）、Kafka-UI。

- 单节点副本因子适配：`KAFKA_OFFSETS_TOPIC_REPLICATION_FACTOR=1`，解决 `__consumer_offsets` 创建失败导致消费者无法加入组的问题
- MySQL 时区：`--default-time-zone=+08:00`，JDBC 侧 `connectionTimeZone=Asia/Shanghai`
- `@EnableKafka` 显式开启 Kafka 监听器（Spring Boot 3.x 不会自动激活 `@KafkaListener`）

### 5. 时间戳与时区修复

`createTime` / `updateTime` 在代码层显式赋值 `LocalDateTime.now()`，结合 MySQL 容器时区和 JDBC `serverTimezone` + `connectionTimeZone`，确保全链路时间一致。

### 6. 日志隔离

`logback-spring.xml` 将 Kafka 客户端日志独立控制为 INFO 级别，避免业务调试日志被 Kafka 心跳、poll 轮询淹没。

## 原版功能（保留）

- Redis 短信登录 + Token 双拦截器刷新
- 商铺列表缓存 + 缓存穿透（空值缓存）/ 击穿（互斥锁 + 逻辑过期）
- Lua 脚本实现秒杀库存扣减 + 一人一单原子性
- Redisson 可重入分布式锁
- 滚动分页查询探店笔记
- 好友关注 / 共同关注、达人探店、点赞排行榜

## 项目结构

```
hm-dianping/
├── nginx/                    # 前端静态文件
│   ├── conf/nginx.conf       #   nginx 配置
│   └── html/                 #   页面
├── src/main/java/com/hmdp/
│   ├── config/               # 配置（Kafka、Redisson、MVC）
│   ├── consumer/             # Kafka 消费者
│   ├── controller/           # 接口层
│   ├── entity/               # 实体
│   ├── limiter/              # 限流组件（注解、AOP、异常）
│   ├── service/              # 业务逻辑
│   └── utils/                # 工具（缓存、锁、ID 生成）
├── src/main/resources/
│   ├── db/hmdp.sql           # 数据库初始化
│   ├── seckill.lua           # 秒杀 Lua 脚本
│   ├── limiter.lua           # 限流 Lua 脚本
│   ├── application.yml       # 应用配置
│   └── logback-spring.xml    # 日志配置
├── docker-compose.yml        # 中间件编排
└── pom.xml
```
