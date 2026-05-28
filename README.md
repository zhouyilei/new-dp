# 本地生活服务平台

基于 Spring Boot 3.1.12 的本地生活服务系统，提供商铺展示、优惠券秒杀等功能。

## 技术栈

**后端**
- Java 17 / Spring Boot 3.1.12 / MyBatis-Plus 3.5.6
- MySQL 8.0 / Redis 7 / Kafka 3.7.0 (KRaft) / Redisson 3.25.0
- Hutool 5.8.22 / Lombok 1.18.34

**前端**
- Vue 3 / Vite 5 / Element Plus / Axios / Pinia

**基础设施**
- Docker Compose 容器化部署

## 快速启动

### 1. 启动中间件

```bash
docker-compose up -d
```

启动服务：
| 服务 | 端口 | 说明 |
|------|------|------|
| MySQL | 3306 | 数据库（自动初始化） |
| Redis | 6379 | 缓存（密码：123321） |
| Kafka | 9092 | 消息队列 |
| Kafka-UI | 8083 | Kafka 管理界面 |
| Frontend | 3000 | 前端服务 |

### 2. 启动后端

使用 IDEA 运行 `NewDPApplication.java`，或命令行：

```bash
mvn spring-boot:run
```

后端服务地址：http://localhost:8081

### 3. 访问前端

访问 http://localhost:3000

## 功能特性

### 商户浏览
- 商户分类展示
- 按类型筛选商户
- 商铺详情查看

### 优惠券系统
- 普通优惠券购买
- 秒杀优惠券（Redis + Kafka 异步架构）

### 秒杀系统架构

```
请求 → Lua 原子扣库存（Redis）
          ↓
   Kafka 异步发送订单
          ↓
   SeckillOrderConsumer 消费落库
```

### 核心技术点
- **分布式锁**：Redis SETNX + Lua 安全释放 / Redisson 可重入锁
- **缓存策略**：空值防穿透、互斥锁防击穿、逻辑过期
- **滑动窗口限流**：Redis ZSet + Lua + AOP，支持 METHOD/IP/USER 维度
- **对账补发**：定时任务对比 Redis 与 MySQL，补发缺失订单
- **ID 生成**：时间戳 + Redis 原子计数器，生成 64 位唯一 ID

## 项目结构

```
newDP/
├── frontend/                     # Vue 3 前端
│   ├── src/
│   │   ├── api/                  # API 接口
│   │   ├── components/           # 公共组件
│   │   ├── router/               # 路由配置
│   │   ├── stores/               # Pinia 状态管理
│   │   └── views/                # 页面视图
│   └── vite.config.js            # Vite 配置
├── src/main/java/com/newdp/
│   ├── config/                   # 配置类
│   ├── consumer/                 # Kafka 消费者
│   ├── controller/               # REST 控制器
│   ├── entity/                   # 实体类
│   ├── limiter/                  # 限流组件
│   ├── mapper/                   # MyBatis-Plus Mapper
│   ├── service/                  # 业务逻辑
│   └── utils/                    # 工具类
├── src/main/resources/
│   ├── db/newdp.sql              # 数据库初始化脚本
│   ├── mapper/                   # MyBatis XML
│   ├── lua/                      # Lua 脚本
│   └── application.yml           # 应用配置
├── docker-compose.yml            # Docker 编排
└── pom.xml                       # Maven 配置
```

## 环境变量

| 变量 | 默认值 | 说明 |
|------|--------|------|
| MYSQL_USERNAME | root | MySQL 用户名 |
| MYSQL_PASSWORD | 1234 | MySQL 密码 |
| REDIS_PASSWORD | 123321 | Redis 密码 |
| KAFKA_BOOTSTRAP_SERVERS | localhost:9092 | Kafka 地址 |

## License

MIT
