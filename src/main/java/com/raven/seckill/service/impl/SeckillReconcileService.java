package com.raven.seckill.service.impl;

import com.raven.seckill.integration.redis.RedisStockGateway;
import com.raven.seckill.repository.SeckillActivityRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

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

    @Scheduled(fixedDelay = 60000)
    public void reconcile() {
        Long activityId = 1L;
        int dbStock = activityRepository.countAvailableStock(activityId);
        String redisStock = stringRedisTemplate.opsForValue().get(RedisStockGateway.stockKey(activityId));
        log.info("reconcile stock, activityId={}, dbStock={}, redisStock={}", activityId, dbStock, redisStock);
    }
}
