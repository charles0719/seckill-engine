package com.raven.seckill.repository;

public interface OutboxEventRepository {

    void saveOrderCreatedEvent(String orderNo, Long userId, Long activityId);
}
