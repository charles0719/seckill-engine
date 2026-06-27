# seckill-engine

一个纯秒杀核心链路的生产化示例项目，刻意去掉 RPC、复杂业务壳子，只保留秒杀真正要扛住的部分：

- 入口限流与防刷
- Redis 预热与本地售罄标记
- Lua 原子预扣库存
- RabbitMQ 异步削峰
- MySQL 事务性最终扣减与下单
- 幂等、防重复下单、防超卖
- 对账补偿、死信重试、可观测性

这个项目是基于前面几个 GitHub 秒杀项目的优点做的“收敛版”：

- 吸收 `miaosha` 的完整链路意识：预热、验证码、动态路径、异步削峰、结果轮询
- 吸收 `jseckill` 的 MQ 削峰思路，但把库存闭环补完整
- 补上这几个项目普遍缺失的生产能力：Lua 原子脚本、消费幂等、补偿对账、Outbox、监控告警

项目现在只保留 JDBC 这一套实现，避免演示代码和生产代码混在一起。

## 1. 项目定位

这不是一个“大而全”的商城，也不是一个夹杂 RPC 的演示工程，而是一个适合下面两类场景的 demo：

1. 面试时讲“秒杀系统完整链路”
2. 自己搭建一个生产级秒杀项目的最小参考骨架

## 2. 技术栈

- Java 17
- Spring Boot 3
- Spring Web
- Spring Data Redis
- Spring AMQP
- Spring JDBC
- MySQL
- Redis
- RabbitMQ
- Micrometer + Actuator

## 3. 项目结构

```text
seckill-engine
├── docs
│   ├── ARCHITECTURE.md
│   └── OPERATIONS.md
├── sql
│   └── schema.sql
├── src/main/java/com/raven/seckill
│   ├── config
│   ├── controller
│   ├── domain
│   ├── integration
│   │   ├── mq
│   │   └── redis
│   ├── repository
│   └── service
└── src/main/resources
    ├── application.yml
    └── lua/seckill_pre_deduct.lua
```

## 4. 核心链路

### 4.1 秒杀请求主链路

```mermaid
flowchart TD
    A[用户请求秒杀] --> B[网关限流/黑名单/设备校验]
    B --> C[秒杀服务校验活动时间、动态路径、幂等请求号]
    C --> D[执行 Lua 脚本原子预扣 Redis 库存]
    D -->|库存不足| E[快速失败]
    D -->|重复下单| F[直接返回重复]
    D -->|预扣成功| G[发送 RabbitMQ 消息]
    G --> H[消费者串行或分片消费]
    H --> I[MySQL 事务扣减库存]
    I --> J[创建秒杀订单]
    J --> K[写消费日志与 Outbox 事件]
    K --> L[返回排队中/轮询结果]
```

### 4.2 为什么要分成两段库存

- Redis 库存：负责高并发入口快速拦截，抗流量
- MySQL 库存：负责最终真实扣减，保最终一致

这两段不能混为一谈。生产里真正的关键不是“有没有 Redis”，而是：

- Redis 预扣是否原子
- MQ 是否至少一次投递
- DB 扣减是否有事务与条件更新
- 消费是否幂等
- Redis 和 DB 出现偏差后怎么补偿

## 5. 生产标准设计点

### 5.1 防超卖

双保险：

1. Redis Lua 原子判断库存后再 `decr`
2. MySQL 扣减使用条件更新

```sql
update seckill_activity
set available_stock = available_stock - 1,
    version = version + 1
where id = ?
  and available_stock > 0
  and status = 1;
```

即使 Redis 有极端异常，DB 这一层也不会允许库存扣成负数。

### 5.2 防重复下单

三层拦截：

1. Redis 用户集合快速去重
2. 订单表唯一索引 `uk_activity_user`
3. 消费日志 / 请求号幂等

### 5.3 为什么必须上 Lua

如果只写两条 Redis 命令，比如先 `get stock` 再 `decr`，并发下会有竞态窗口。  
Lua 的价值就是把这几个动作放到 Redis 单线程里一次做完：

- 判断是否重复下单
- 判断库存是否充足
- 原子预扣库存
- 记录本次请求

### 5.4 为什么还要 MQ

因为秒杀不只是“能不能扣库存”，还要“数据库能不能扛住”。

MQ 的核心作用：

- 削峰填谷
- 把入口 RT 稳住
- 让 DB 以可控速率完成最终落单

### 5.5 为什么还要补偿与对账

只要链路里有 Redis + MQ + MySQL，就不可能完全依赖一次成功。

必须准备下面几类兜底：

- Redis 预扣成功，但 MQ 发送失败
- MQ 已消费，但 DB 事务失败
- DB 下单成功，但回写状态失败
- Redis 库存和 DB 库存出现偏差

本项目给出两类兜底方案：

1. 实时补偿：发送失败或消费异常时立即修复 Redis 预扣
2. 离线对账：定时扫描活动库存、消费日志、订单数据，纠偏 Redis 与 DB

### 5.6 `outbox_event` 是做什么的

`outbox_event` 是本地消息表，用来承接“订单事务已经成功，但后续事件还没可靠发出去”的问题。

典型场景是：

1. 数据库扣库存成功
2. 订单创建成功
3. 这时如果你还要通知别的系统，或者后面要发支付、履约、营销事件

如果只是在事务提交后直接发 MQ，一旦这里宕机，就会出现：

- 订单已经成功
- 但后续事件丢了

所以更稳妥的做法是：

1. 在同一个本地事务里先把业务数据和 `outbox_event` 一起写入 MySQL
2. 后台任务再扫 `outbox_event`
3. 成功发出去后把 `status` 改成已发送

这样业务成功和事件待发送就绑定在一起了。

当前项目里，这一段已经补成完整闭环：

1. 下单事务里写 `seckill_order` 和 `outbox_event`
2. `OutboxDispatcherService` 定时扫描 `status=0` 的事件
3. 扫到后投递到 `seckill.order.created` 路由
4. 投递成功后更新 `outbox_event.status=1`

## 6. 核心业务接口

### 6.1 发起秒杀

```http
POST /api/seckill/{activityId}/request
Content-Type: application/json

{
  "userId": 10001,
  "requestId": "9f8ee2fa-3f3f-45c8-a64c-1f8d8b69e901",
  "pathToken": "dynamic-path-token",
  "verifyCode": "7621"
}
```

返回：

- `ACCEPTED`：进入排队
- `SOLD_OUT`：已售罄
- `REPEATED`：重复下单
- `REJECTED`：校验失败

### 6.2 查询秒杀结果

```http
GET /api/seckill/{activityId}/result?userId=10001
```

返回：

- `SUCCESS`：已下单，带订单号
- `QUEUEING`：仍在排队
- `FAILED`：失败

## 7. 面试时怎么讲这个项目

一句话版本：

> 这是一个纯秒杀核心链路项目，入口用 Redis + Lua 做原子预扣和防重复，用 RabbitMQ 做异步削峰，消费者里用 MySQL 事务做最终扣减与下单，再通过幂等日志、Outbox 和定时对账保证最终一致，重点不是“上了多少中间件”，而是把防超卖、防重单、削峰、补偿这几件事闭环做完整。

## 8. 本项目相比常见 demo 的提升点

| 能力项 | 一般 demo | 本项目 |
|---|---|---|
| Redis 扣库存 | `get` + `decr` 分两步 | Lua 原子脚本 |
| MQ 消费 | 只做异步通知 | 真正承接库存闭环 |
| DB 扣减 | 普通更新 | 条件更新 + 事务 |
| 重复消费 | 缺失或弱 | 请求号幂等 + 消费日志 |
| 失败补偿 | 基本没有 | 实时回补 + 离线对账 |
| 业务边界 | 混杂 RPC/商城流程 | 只保留秒杀核心逻辑 |

## 9. 启动前准备

需要本地具备：

- MySQL 8+
- Redis 7+
- RabbitMQ 3.12+

执行：

1. 导入 [sql/schema.sql](./sql/schema.sql)
2. 修改 [src/main/resources/application.yml](./src/main/resources/application.yml)
3. 启动前先把活动库存预热到 Redis
4. 启动应用

预热示例：

```bash
redis-cli set seckill:stock:1 100
redis-cli del seckill:users:1
redis-cli del seckill:requests:1
redis-cli del seckill:result:1
```

## 10. 后续可继续增强的点

- 接入 Sentinel / Resilience4j 做网关级限流降级
- 动态路径令牌改成真正的短 TTL 签名令牌
- 使用分片队列按活动维度有序消费
- 对账任务支持自动生成修复工单
- 接入 Prometheus + Grafana + 告警平台
