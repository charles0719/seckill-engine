package com.raven.seckill.repository;

import java.util.Optional;

public interface SeckillOrderRepository {

    boolean existsByRequestId(String requestId);

    boolean existsByActivityIdAndUserId(Long activityId, Long userId);

    String createOrder(String requestId, Long activityId, Long goodsId, Long userId);

    Optional<String> findOrderNo(Long activityId, Long userId);
}
