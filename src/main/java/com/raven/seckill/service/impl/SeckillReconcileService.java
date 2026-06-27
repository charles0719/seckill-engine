package com.raven.seckill.service.impl;

import com.raven.seckill.integration.redis.RedisStockGateway;
import com.raven.seckill.repository.SeckillActivityRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

/**
 * 秒杀对账服务。
 * 示例里先演示最基础的库存对账：定时比对 Redis 库存和 DB 库存。
 * 真实项目可以继续扩展成自动修复、补偿工单、告警通知。
 */
@Service
public class SeckillReconcileService {

    private static final Logger log = LoggerFactory.getLogger(SeckillReconcileService.class);

    private final SeckillActivityRepository activityRepository;
    private final StringRedisTemplate stringRedisTemplate;

    public SeckillReconcileService(SeckillActivityRepository activityRepository,
                                   StringRedisTemplate stringRedisTemplate) {
        this.activityRepository = activityRepository;
        this.stringRedisTemplate = stringRedisTemplate;
    }

    /**
     * 定时打印库存差异，用于发现 Redis 预扣和 DB 最终库存之间的偏差。
     */
    @Scheduled(fixedDelay = 60000)
    public void reconcile() {
        Long activityId = 1L;
        int dbStock = activityRepository.countAvailableStock(activityId);
        String redisStock = stringRedisTemplate.opsForValue().get(RedisStockGateway.stockKey(activityId));
        log.info("reconcile stock, activityId={}, dbStock={}, redisStock={}", activityId, dbStock, redisStock);
    }
}
