package com.raven.seckill.repository;

public interface SeckillActivityRepository {

    boolean deductStock(Long activityId);

    Long findGoodsId(Long activityId);

    int countAvailableStock(Long activityId);
}
