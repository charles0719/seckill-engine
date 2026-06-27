package com.raven.seckill.service.impl;

import com.raven.seckill.domain.SeckillOrderMessage;
import com.raven.seckill.integration.redis.RedisStockGateway;
import com.raven.seckill.repository.OutboxEventRepository;
import com.raven.seckill.repository.SeckillActivityRepository;
import com.raven.seckill.repository.SeckillOrderRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 异步下单服务。
 * 这是整个秒杀链路里最关键的一层，负责把 Redis 里的“预扣成功”
 * 转成数据库里的“最终扣减成功 + 订单创建成功”。
 */
@Service
public class SeckillAsyncOrderService {

    private static final Logger log = LoggerFactory.getLogger(SeckillAsyncOrderService.class);

    private final SeckillActivityRepository activityRepository;
    private final SeckillOrderRepository orderRepository;
    private final OutboxEventRepository outboxEventRepository;
    private final RedisStockGateway redisStockGateway;

    public SeckillAsyncOrderService(SeckillActivityRepository activityRepository,
                                    SeckillOrderRepository orderRepository,
                                    OutboxEventRepository outboxEventRepository,
                                    RedisStockGateway redisStockGateway) {
        this.activityRepository = activityRepository;
        this.orderRepository = orderRepository;
        this.outboxEventRepository = outboxEventRepository;
        this.redisStockGateway = redisStockGateway;
    }

    /**
     * 消费 MQ 消息后执行最终下单。
     * 处理顺序是：
     * 1. 幂等判断，防止重复消费
     * 2. DB 条件扣减库存
     * 3. 创建订单
     * 4. 写 Outbox 事件
     * 5. 回写 Redis 秒杀结果
     *
     * 只要 DB 扣减或订单创建失败，就回滚 Redis 预扣。
     */
    @Transactional
    public void createOrder(SeckillOrderMessage message) {
        if (orderRepository.existsByRequestId(message.requestId())) {
            log.info("duplicate message ignored, requestId={}", message.requestId());
            return;
        }
        if (orderRepository.existsByActivityIdAndUserId(message.activityId(), message.userId())) {
            redisStockGateway.markFailed(message.activityId(), message.userId(), "duplicate-order");
            return;
        }

        boolean deducted = activityRepository.deductStock(message.activityId());
        if (!deducted) {
            redisStockGateway.rollbackPreDeduct(message.activityId(), message.userId(), message.requestId());
            redisStockGateway.markFailed(message.activityId(), message.userId(), "db-stock-not-enough");
            return;
        }

        try {
            String orderNo = orderRepository.createOrder(
                    message.requestId(),
                    message.activityId(),
                    message.goodsId(),
                    message.userId()
            );
            outboxEventRepository.saveOrderCreatedEvent(orderNo, message.userId(), message.activityId());
            redisStockGateway.markOrderResult(message.activityId(), message.userId(), orderNo);
            log.info("seckill order created, orderNo={}, activityId={}, userId={}",
                    orderNo, message.activityId(), message.userId());
        } catch (RuntimeException ex) {
            redisStockGateway.rollbackPreDeduct(message.activityId(), message.userId(), message.requestId());
            redisStockGateway.markFailed(message.activityId(), message.userId(), "create-order-exception");
            throw ex;
        }
    }
}
