package com.raven.seckill.service.impl;

import com.raven.seckill.integration.redis.RedisStockGateway;
import com.raven.seckill.repository.SeckillActivityRepository;
import com.raven.seckill.service.SeckillWarmupService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

/**
 * Redis 预热服务。
 * 在活动开始前把库存和相关运行态 Key 预先准备好，避免活动瞬间再去临时加载。
 */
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
    /**
     * 预热活动库存，并清掉上一次活动遗留的用户集合、请求记录和结果缓存。
     */
    public void warmupActivity(Long activityId) {
        int stock = activityRepository.countAvailableStock(activityId);
        stringRedisTemplate.opsForValue().set(RedisStockGateway.stockKey(activityId), String.valueOf(stock));
        stringRedisTemplate.delete(RedisStockGateway.userKey(activityId));
        stringRedisTemplate.delete(RedisStockGateway.requestKey(activityId));
        stringRedisTemplate.delete(RedisStockGateway.resultKey(activityId));
        log.info("warmup activity to redis, activityId={}, stock={}", activityId, stock);
    }
}
