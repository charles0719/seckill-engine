package com.raven.seckill.service;

/**
 * 秒杀活动预热服务。
 * 负责把活动库存和运行态缓存提前装载到 Redis。
 */
public interface SeckillWarmupService {

    /**
     * 预热指定活动。
     */
    void warmupActivity(Long activityId);
}
