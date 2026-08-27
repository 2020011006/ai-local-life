# Architecture

## 秒杀下单链路

```mermaid
sequenceDiagram
    participant C as Client
    participant API as Seckill API
    participant R as Redis + Lua
    participant MQ as RocketMQ
    participant W as Order Consumer
    participant DB as MySQL

    C->>API: POST /vouchers/{id}/seckill
    API->>R: 活动时间 + 库存 + 一人一单原子预检
    alt 资格不通过
        R-->>API: SOLD_OUT / DUPLICATE / NOT_STARTED
        API-->>C: 404/409 业务错误
    else 资格通过
        R-->>API: 预扣成功
        API->>MQ: OrderCommand
        API-->>C: 202 + orderId
        MQ->>W: 异步消费（失败自动重试）
        W->>DB: stock > 0 条件扣减
        W->>DB: INSERT order（唯一索引兜底）
    end
```

`dev` Profile 把 Redis + Lua 替换为同语义的进程内原子状态机，把 RocketMQ 替换为独立线程池，因此外部 API 和业务编排不变。

## 商家二级缓存

```mermaid
flowchart LR
    A[商家查询] --> B{Caffeine L1}
    B -->|命中| E{逻辑过期?}
    B -->|未命中| C{Redis L2}
    C -->|命中| E
    C -->|未命中| D{BloomFilter}
    D -->|明确不存在| N[短 TTL 空值]
    D -->|可能存在| DB[(MySQL)]
    DB --> W[写 L2 + L1]
    E -->|否| R[返回数据]
    E -->|是| R
    E -->|是且抢到锁| BG[后台重建缓存]
```

- 物理 TTL 防止长期占用与雪崩风险；逻辑 TTL 用于热点数据平滑刷新。
- 分布式锁使用随机 owner token，释放时用 Lua 比较 token，避免误删其他实例的锁。
- 商家更新事务成功后同时删除 L1 和 L2；下一次查询回源重建。

## 智能客服链路

```mermaid
sequenceDiagram
    participant U as User
    participant API as Chat API
    participant LC as LangChain4j AiServices
    participant M as Redis ChatMemoryStore
    participant Q as DashScope Qwen
    participant T as MerchantTools
    participant DB as Merchant Cache/DB

    U->>API: conversationId + message
    API->>LC: userId:conversationId
    LC->>M: 读取最近会话
    LC->>Q: 提示词 + 记忆 + 用户问题
    Q->>T: 查询商家/优惠工具
    T->>DB: 读取真实业务数据
    DB-->>T: 商家资料
    T-->>Q: 工具结果
    Q-->>LC: 客服回答
    LC->>M: 更新消息窗口并刷新 TTL
    LC-->>API: answer
    API-->>U: 统一 JSON 响应
```

