package com.raven.seckill.service.impl;

import com.raven.seckill.integration.redis.RedisStockGateway;
import com.raven.seckill.repository.SeckillActivityRepository;
import com.raven.seckill.service.SeckillWarmupService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

@Service
public class RedisSeckillWarmupService implements SeckillWarmupService {

    private static final Logger log = LoggerFactory.getLogger(RedisSeckillWarmupService.class);

    private final StringRedisTemplate stringRedisTemplate;
    private final SeckillActivityRepository activityRepository;

    public RedisSeckillWarmupService(StringRedisTemplate stringRedisTemplate,
                                     SeckillActivityRepository activityRepository) {
        this.stringRedisTemplate = stringRedisTemplate;
        this.activityRepository = activityRepository;
    }

    @Override
    public void warmupActivity(Long activityId) {
        int stock = activityRepository.countAvailableStock(activityId);
        stringRedisTemplate.opsForValue().set(RedisStockGateway.stockKey(activityId), String.valueOf(stock));
        stringRedisTemplate.delete(RedisStockGateway.userKey(activityId));
        stringRedisTemplate.delete(RedisStockGateway.requestKey(activityId));
        stringRedisTemplate.delete(RedisStockGateway.resultKey(activityId));
        log.info("warmup activity to redis, activityId={}, stock={}", activityId, stock);
    }
}
