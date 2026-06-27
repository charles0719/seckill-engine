# 架构说明

## 1. 设计目标

这个项目要解决的是“高并发秒杀最核心的问题”，不是商城的所有能力。

重点目标：

- 高并发入口快速失败
- 防止超卖
- 防止重复下单
- 把库存链路闭环做完整
- 出现异常时可补偿、可对账、可观测

## 2. 组件职责

### 2.1 Redis

负责：

- 活动库存预热
- Lua 原子预扣
- 快速重复下单拦截
- 秒杀结果缓存
- 活动本地售罄前的第一层流量挡板

不负责：

- 最终真实库存口径
- 最终订单口径

### 2.2 RabbitMQ

负责：

- 削峰填谷
- 异步化 DB 写入
- 控制下游库存扣减速率

### 2.3 MySQL

负责：

- 最终库存真实扣减
- 最终订单落库
- 幂等唯一约束
- 对账基准数据

## 3. 关键设计

### 3.1 本地售罄标记

`localSoldOutMap` 的价值不是保证一致性，而是：

- Redis 已经返回售罄后
- 让后续请求直接在 JVM 内快速失败
- 少打一次 Redis

这只是性能优化，不是库存正确性的核心。

### 3.2 为什么 Redis 预扣后还要 DB 再扣一次

因为 Redis 库存只是并发流量控制口径。  
真正发货、支付、订单对账，最终还是要以 DB 为准。

所以生产里必须是：

1. Redis 先挡住高并发
2. DB 再做最终真实扣减

### 3.3 幂等怎么做

#### 请求幂等

前端每次秒杀请求带 `requestId`。

用途：

- 防止客户端重试导致多次排队
- 防止 MQ 重复消费造成重复下单

#### 业务幂等

订单表要有：

- `uk_request_id`
- `uk_activity_user`

即：

- 同一请求只能落一次单
- 同一用户同一活动只能成功一次

### 3.4 补偿策略

#### 实时补偿

场景：

- MQ 发送失败
- DB 扣减失败
- 创建订单异常

动作：

- 回补 Redis 库存
- 清理 Redis 去重痕迹
- 标记用户结果为失败

#### 离线对账

场景：

- 进程宕机
- 网络闪断
- 消费状态不明

动作：

- 对比 Redis 库存和 DB 库存
- 对比请求记录和订单记录
- 发现异常后修正 Redis，或生成人工工单

### 3.5 为什么只保留 JDBC 实现

这个版本不再保留 `InMemory` 实现，原因很直接：

- 你的目标是看生产链路，不是看玩具实现
- 两套仓储并存会让阅读路径分叉
- 秒杀最关键的地方，本来就应该落到真实 SQL、唯一索引、事务和消息表

所以当前项目统一按 JDBC 口径来理解：

- 库存扣减看 `update ... available_stock > 0`
- 幂等看唯一索引和查询判断
- 事件一致性看 `outbox_event`

### 3.6 `outbox_event` 的职责

`outbox_event` 可以理解成“业务事件待发送表”。

它解决的问题是：

- 订单事务已经提交
- 但后续事件发送还没完成

如果没有这张表，系统在“订单提交成功”和“发送 MQ/通知下游”之间宕机，就会丢事件。

有了它以后，链路会变成：

1. 在同一个事务里写订单、写 `outbox_event`
2. 后台任务扫描 `status=0` 的事件
3. 投递成功后把事件状态改为已发送

这样就把“业务成功”和“后续事件待发送”绑定到了同一个本地事务里。

当前项目已经把这条链路补到可运行级别：

- `SeckillAsyncOrderService` 负责写 `outbox_event`
- `OutboxDispatcherService` 负责定时扫描未发送事件
- `OutboxEventProducer` 负责把事件发到 MQ
- `OrderCreatedConsumer` 负责演示下游如何接收事件

## 4. 标准时序图

```mermaid
sequenceDiagram
    participant U as User
    participant S as SeckillService
    participant R as Redis
    participant M as RabbitMQ
    participant C as Consumer
    participant D as MySQL

    U->>S: 秒杀请求(activityId,userId,requestId)
    S->>S: 校验动态路径/验证码/活动时间
    S->>R: 执行 Lua 预扣库存
    alt 库存不足或重复
        R-->>S: fail
        S-->>U: 直接失败
    else 预扣成功
        R-->>S: accepted
        S->>M: 投递创建订单消息
        S-->>U: 排队中
        M->>C: 消费消息
        C->>D: 条件扣减库存
        C->>D: 创建订单
        C->>D: 写消费日志/Outbox
        C->>R: 回写秒杀结果
    end
```

## 5. 为什么这个版本更接近生产

因为它刻意把最容易被 demo 忽略的点补上了：

- Lua 原子性
- 最终库存闭环
- 请求级幂等
- 用户级唯一约束
- 失败回补
- 定时对账
- Outbox 事件落库

如果你要把它继续做成真项目，优先继续补下面三块：

1. 网关层限流与风控
2. 真正的 DB Repository 实现
3. Prometheus / Grafana / 告警平台接入
