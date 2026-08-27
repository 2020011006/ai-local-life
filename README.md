# 邻里集：AI 驱动的本地生活服务平台

![Java](https://img.shields.io/badge/Java-17-ED8B00?logo=openjdk&logoColor=white)
![Spring Boot](https://img.shields.io/badge/Spring%20Boot-3.5.9-6DB33F?logo=springboot&logoColor=white)
![MySQL](https://img.shields.io/badge/MySQL-8.4-4479A1?logo=mysql&logoColor=white)
![Redis](https://img.shields.io/badge/Redis-7.4-DC382D?logo=redis&logoColor=white)
![RocketMQ](https://img.shields.io/badge/RocketMQ-5.3-D77310)
![Tests](https://img.shields.io/badge/tests-9%20passed-brightgreen)

一个可直接在 IntelliJ IDEA 中运行的本地生活服务项目，包含响应式用户端、商家管理后台、高并发秒杀、二级缓存和基于阿里云百炼 Qwen 的 AI 客服。

项目同时提供两种运行方式：默认 `dev` 模式无需安装任何中间件或配置模型 Key，适合快速体验和自动化测试；`prod` 模式接入真实 MySQL、Redis、RocketMQ 与百炼 Qwen，用于验证完整业务链路。

## 项目亮点

- **高并发秒杀**：Redis + Lua 原子完成库存预扣减与一人一单判断，RocketMQ 异步落单，MySQL 条件更新和唯一索引最终兜底。
- **多级缓存治理**：Caffeine L1 + Redis L2 + 布隆过滤器 + 空值缓存 + 逻辑过期 + 异步重建，覆盖缓存穿透与缓存击穿场景。
- **实时 AI 客服**：百炼 Qwen 通过 LangChain4j 工具读取真实商家和优惠数据，Redis 保存按用户隔离的多轮会话记忆。
- **商家管理闭环**：支持商家搜索、新增与编辑；保存后立即写入数据库、更新布隆过滤器并清理相关缓存。
- **新商家无需训练模型**：AI 每次通过工具查询最新数据库，新商家保存后即可被下一轮对话检索。
- **前后端一体发布**：用户端和管理后台由 Spring Boot 静态资源直接托管，无需安装 Node.js 或单独启动前端服务。
- **双运行模式**：`dev` 使用 H2、本地缓存、本地异步队列和规则客服；`prod` 切换到完整真实基础设施。

## 在线功能入口

应用启动后可以访问：

| 功能 | 地址 |
|---|---|
| 用户端 | <http://localhost:8080/> |
| 商家管理后台 | <http://localhost:8080/admin/> |
| 健康检查 | <http://localhost:8080/actuator/health> |
| H2 控制台（仅 `dev`） | <http://localhost:8080/h2-console> |

管理后台默认口令是 `local-life-admin`，仅用于本地演示。使用 `prod` 或公开部署时必须通过 `ADMIN_KEY` 环境变量修改。

## 系统架构

```mermaid
flowchart LR
    WEB[用户端 / 管理后台] --> API[Spring Boot REST API]
    API --> MYSQL[(MySQL / H2)]
    API --> L1[Caffeine L1]
    L1 --> L2[(Redis L2)]
    API --> LUA[Redis Lua 秒杀闸门]
    LUA --> MQ[RocketMQ]
    MQ --> ORDER[异步订单消费者]
    ORDER --> MYSQL
    WEB --> CHAT[AI 客服接口]
    CHAT --> QWEN[百炼 Qwen]
    QWEN --> TOOLS[LangChain4j MerchantTools]
    TOOLS --> MYSQL
    CHAT --> MEMORY[(Redis 会话记忆)]
```

更详细的调用链和模块说明见 [docs/architecture.md](docs/architecture.md)。

## 技术栈

| 分类 | 技术 |
|---|---|
| 基础框架 | Java 17、Spring Boot 3.5.9、Maven |
| 数据访问 | MyBatis-Plus、MySQL 8.4、H2 |
| 缓存与并发 | Redis 7.4、Lua、Caffeine、Guava BloomFilter |
| 消息队列 | Apache RocketMQ 5.3.2 |
| AI | LangChain4j、阿里云百炼 Qwen、Redis ChatMemoryStore |
| 前端 | HTML、CSS、原生 JavaScript，与 Spring Boot 一体打包 |
| 测试 | JUnit 5、Spring Boot Test、MockMvc、Awaitility |

## 快速开始：零依赖运行

### 环境要求

- JDK 17
- Maven 3.9 或 IntelliJ IDEA 自带 Maven
- IntelliJ IDEA 2023.3 或更高版本（可选）

### 使用 IDEA

1. 克隆或下载项目。
2. 在 IDEA 中选择 **File → Open**，打开项目根目录或 `pom.xml`。
3. 在 **File → Project Structure → Project** 中把 **Project SDK** 设为 JDK 17。
4. 等待 Maven 依赖下载完成。
5. 运行 `src/main/java/com/example/locallife/LocalLifeApplication.java`。
6. 控制台出现 `Started LocalLifeApplication` 后访问 <http://localhost:8080/>。

没有指定 Profile 时默认使用 `dev`，不需要 MySQL、Redis、RocketMQ、Docker 或百炼 API Key。

### 使用命令行

```bash
mvn clean spring-boot:run
```

也可以构建可执行 JAR：

```bash
mvn clean package
java -jar target/ai-local-life-1.0.0.jar
```

`dev` 模式的 H2 控制台连接信息：

```text
JDBC URL: jdbc:h2:mem:local_life
User Name: sa
Password: 留空
```

## 完整运行：Docker 中间件 + 百炼 Qwen

### 1. 启动基础设施

请先安装并启动 Docker Desktop，然后在项目根目录执行：

```bash
docker compose up -d
docker compose ps
```

Compose 会启动以下服务：

| 服务 | 宿主机端口 | 容器端口 |
|---|---:|---:|
| MySQL | `3307` | `3306` |
| Redis | `6380` | `6379` |
| RocketMQ NameServer | `9876` | `9876` |
| RocketMQ Broker | `10909`、`10911`、`10912` | 同左 |

首次创建 MySQL 容器时，[mysql-init.sql](src/main/resources/db/mysql-init.sql) 会自动建库、建表并写入演示数据。初始化脚本只在全新数据卷创建时执行。

### 2. 配置本地环境变量

复制 [.env.example](.env.example) 中的变量到你自己的本地环境或 IDEA 运行配置。`.env` 已被 `.gitignore` 忽略，不要把真实 Key 写进 Git 可追踪文件。

PowerShell 示例：

```powershell
$env:SPRING_PROFILES_ACTIVE = "prod"
$env:DASHSCOPE_API_KEY = "你的百炼 API Key"
$env:ADMIN_KEY = "请替换为复杂管理口令"
mvn spring-boot:run
```

Bash 示例：

```bash
export SPRING_PROFILES_ACTIVE=prod
export DASHSCOPE_API_KEY="你的百炼 API Key"
export ADMIN_KEY="请替换为复杂管理口令"
mvn spring-boot:run
```

在 IDEA 中可以新建一个 Spring Boot 运行配置，将 Active profiles 设为 `prod`，然后在 **Run → Edit Configurations → Environment variables** 中添加 `DASHSCOPE_API_KEY` 和 `ADMIN_KEY`。本项目已在 `.gitignore` 中忽略 `.run/`，本地运行配置不会上传到 GitHub。

### 3. 检查完整环境

```text
http://localhost:8080/actuator/health
http://localhost:8080/
http://localhost:8080/admin/
```

在管理后台新增商家后，刷新用户端可以看到新商家；随后直接向 AI 询问该商家的地址、电话、营业时间或优惠，即可验证实时工具查询。

## 环境变量

| 环境变量 | 默认值 | 说明 |
|---|---|---|
| `SPRING_PROFILES_ACTIVE` | `dev` | 使用真实中间件时设为 `prod` |
| `DB_URL` | `jdbc:mysql://localhost:3307/local_life?...` | MySQL JDBC 地址 |
| `DB_USERNAME` | `root` | MySQL 用户名 |
| `DB_PASSWORD` | `root` | MySQL 密码；公开部署时必须修改 |
| `REDIS_HOST` | `localhost` | Redis 主机 |
| `REDIS_PORT` | `6380` | Docker 映射到宿主机的 Redis 端口 |
| `REDIS_PASSWORD` | 空 | Redis 密码 |
| `ROCKETMQ_NAME_SERVER` | `localhost:9876` | RocketMQ NameServer 地址 |
| `DASHSCOPE_API_KEY` | 无 | `prod` 必填，阿里云百炼 API Key |
| `ADMIN_KEY` | `local-life-admin` | 管理后台写接口口令，公开部署时必须修改 |

完整示例见 [.env.example](.env.example)。

## dev 与 prod 的区别

| 能力 | `dev` | `prod` |
|---|---|---|
| 关系数据库 | H2 内存数据库 | MySQL 8.4 |
| 秒杀资格闸门 | 进程内原子状态机 | Redis Hash/Set + Lua |
| 异步消息 | Spring 线程池队列 | RocketMQ Topic |
| L2 缓存 | 带 TTL 的进程内 Store | Redis |
| AI 客服 | 可预测的本地规则客服 | 百炼 Qwen + LangChain4j 工具 |
| 会话记忆 | 进程内存 | Redis，按用户与会话隔离 |

`prod` 启动时会校验 `DASHSCOPE_API_KEY`，避免配置遗漏后静默退化成假 AI。

## 商家管理与 AI 实时同步

管理后台位于 <http://localhost:8080/admin/>，支持：

- 查看、搜索和按分类筛选商家；
- 新增商家；
- 编辑已有商家；
- 资料完整度统计；
- 管理口令鉴权；
- 保存后的缓存与布隆过滤器同步。

新商家保存链路：

```text
管理后台 → POST /api/v1/merchants → MySQL
                                  └→ BloomFilter.put(newId)

下一轮 AI 对话 → Qwen → MerchantTools → MerchantService → 最新数据库数据
```

这里不需要重新训练模型。模型负责理解问题和组织答案，商家资料由工具在请求时动态获取。编辑商家时会清除 Caffeine 与 Redis 中的旧详情缓存，避免继续返回旧信息。

## 核心实现

### 秒杀一致性

[seckill-reserve.lua](src/main/resources/scripts/seckill-reserve.lua) 在 Redis 中原子完成活动校验、库存判断、库存预扣减和一人一单记录。资格通过后才向 RocketMQ 发送订单消息；消费者在数据库事务中使用 `stock > 0` 条件更新扣减库存，并依赖 `(user_id, voucher_id)` 唯一索引最终兜底。

消息发送失败时，[seckill-rollback.lua](src/main/resources/scripts/seckill-rollback.lua) 只对已成功预扣的用户执行资格和库存回滚。应用重启不会用数据库库存覆盖 Redis 中已经预扣后的库存。

### 二级缓存

商家详情查询顺序为：

```text
BloomFilter → Caffeine L1 → Redis L2 → MySQL
```

不存在的 ID 先经过布隆过滤器；数据库空结果使用短 TTL 空值缓存。逻辑过期时先返回旧值，再由获取重建锁的线程异步刷新，减少热点 Key 同时回源数据库造成的压力。

### AI 客服

生产客服使用 LangChain4j `AiServices` 组装百炼 Qwen。模型通过 `MerchantTools` 查询商家、推荐商家以及读取店内优惠和秒杀券，回答基于平台实时数据。`RedisChatMemoryStore` 使用 `userId:conversationId` 隔离会话，默认保存最近 20 条消息并设置 24 小时 TTL。

## API 一览

| 方法 | 路径 | 说明 |
|---|---|---|
| `GET` | `/api/v1/merchants` | 查询商家，可使用 `category` 过滤 |
| `GET` | `/api/v1/merchants/{id}` | 查询商家详情，经过二级缓存 |
| `POST` | `/api/v1/merchants` | 新增商家，需 `X-Admin-Key` |
| `PUT` | `/api/v1/merchants/{id}` | 更新商家，需 `X-Admin-Key` |
| `GET` | `/api/v1/vouchers` | 查询秒杀券，可使用 `merchantId` 过滤 |
| `POST` | `/api/v1/vouchers` | 创建秒杀券并初始化资格闸门 |
| `POST` | `/api/v1/vouchers/{id}/seckill` | 秒杀下单，需 `X-User-Id` |
| `GET` | `/api/v1/orders/{id}` | 查询异步订单，需同一 `X-User-Id` |
| `POST` | `/api/v1/chat` | AI 客服对话，需 `X-User-Id` |
| `DELETE` | `/api/v1/chat/{conversationId}` | 清除当前用户的会话记忆 |

可以在 IDEA 中打开 [http/local-life.http](http/local-life.http)，点击请求左侧的运行按钮测试完整接口。

### 新增商家示例

```http
POST /api/v1/merchants HTTP/1.1
Host: localhost:8080
Content-Type: application/json; charset=utf-8
X-Admin-Key: local-life-admin

{
  "name": "梧桐面包房",
  "category": "烘焙甜品",
  "address": "上海市静安区武定路88号",
  "phone": "021-55550088",
  "description": "社区手作面包房，每日现烤欧包与可颂。",
  "promotion": "每晚20点后指定面包八折。",
  "openHours": "07:30-21:30"
}
```

### 秒杀异步语义

秒杀接口返回 HTTP `202 Accepted` 和 `orderId`，表示请求已经通过资格预检并进入异步队列，不代表数据库订单已经落库。客户端应继续轮询响应中的 `statusUrl` 获取最终订单状态。

## 自动化测试

运行全部测试：

```bash
mvn clean test
```

当前验证结果：

```text
Tests run: 9
Failures: 0
Errors: 0
BUILD SUCCESS
```

测试覆盖：

- 200 个并发请求下库存不会超卖；
- 同一用户不能重复获得秒杀资格；
- 消息发送失败后的资格和库存回滚；
- 秒杀请求异步落库与订单查询；
- 商家详情缓存加载和编辑后的 L1/L2 失效；
- 商家新增与管理员口令校验；
- 新商家新增后被 AI 立即查询；
- 布隆过滤器拦截明显不存在的商家 ID；
- 客服在同一会话中保持商家上下文；
- 用户端与商家管理后台静态资源可用性。

项目还在真实 `prod` 环境验证过 MySQL `3307`、Redis `6380`、RocketMQ 和百炼 Qwen 的组合链路。

## 项目结构

```text
.
├── compose.yml                         # MySQL、Redis、RocketMQ
├── docker/rocketmq/                    # RocketMQ Broker 配置
├── docs/architecture.md                # 详细架构说明
├── http/local-life.http                # IDEA HTTP Client 请求集
├── src/main/java/com/example/locallife
│   ├── ai                              # Qwen、LangChain4j 工具与会话记忆
│   ├── cache                           # Caffeine/Redis、逻辑过期、布隆过滤器
│   ├── common                          # 统一响应与异常处理
│   ├── config                          # 配置属性与组件装配
│   ├── controller                      # REST API
│   ├── domain                          # MyBatis-Plus 实体
│   ├── mapper                          # 数据访问
│   ├── order                           # 消息发布、消费与事务落单
│   ├── seckill                         # 本地/Redis Lua 秒杀资格闸门
│   └── service                         # 业务编排
├── src/main/resources
│   ├── db                              # H2/MySQL 初始化脚本
│   ├── scripts                         # 秒杀 Lua 脚本
│   └── static                          # 用户端和商家管理后台
└── src/test                            # 集成测试与并发测试
```

## 上传 GitHub 前的安全检查

提交代码前请确认：

- 没有把真实 `DASHSCOPE_API_KEY` 写入 `.run`、`.env`、`application*.yml` 或 README；
- `.env`、IDEA 工作区、构建产物和日志未被提交；
- 已修改默认 `ADMIN_KEY`、MySQL 密码和 Redis 安全配置；
- 如果某个 API Key 曾经被写入 Git 可追踪文件，应先在服务商控制台轮换旧 Key，再推送仓库；
- `compose.yml` 当前用于本地开发和作品演示，不应不加固地直接暴露到公网。

可以在提交前检查待上传文件：

```bash
git status
git diff --cached
```

## 公网部署说明

本仓库内的 Docker Compose 主要用于本地基础设施演示。若要把服务部署到公网，还应补充：

- 使用云数据库、托管 Redis 或受保护的容器网络；
- 使用 HTTPS 和反向代理；
- 将 `X-Admin-Key` 演示鉴权升级为登录、会话和角色权限控制；
- 限制 Actuator、MySQL、Redis 和 RocketMQ 的公网访问；
- 通过部署平台的 Secret 管理环境变量；
- 配置日志、监控、备份、限流和跨域策略。

## 常见问题

### 为什么新增商家后 AI 不需要重新训练？

商家资料不存储在模型参数中。Qwen 在对话中调用 `MerchantTools`，工具实时查询数据库，因此新增或修改商家后下一次工具调用即可读取新数据。

### 为什么 Docker MySQL 使用 3307？

宿主机 `3306` 经常已经被本地 MySQL 占用，因此 Compose 将容器的 `3306` 映射到宿主机 `3307`。应用默认生产配置已经使用 `3307`。

### 为什么 Redis 使用 6380？

这是为了避免与本机可能已经存在的 `6379` Redis 冲突。容器内部仍然使用标准端口 `6379`。

### `prod` 启动失败并提示缺少 API Key 怎么办？

确认已经在当前终端或 IDEA 运行配置中设置 `DASHSCOPE_API_KEY`。不要把真实 Key 写进可提交到 GitHub 的文件。

## 参考与许可说明

本项目结合了本地生活、秒杀系统和官方组件示例中的公开架构思路，业务代码在本仓库中独立实现。具体参考来源、用途和第三方许可证边界见 [ATTRIBUTIONS.md](ATTRIBUTIONS.md)。

仓库当前未包含统一的项目级 `LICENSE` 文件。如果准备允许他人复制、修改或分发本项目，请在公开发布前根据你的授权意图补充合适的开源许可证；第三方依赖仍分别遵循其自身许可证。
