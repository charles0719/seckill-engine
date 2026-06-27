package com.raven.seckill.service.impl;

import com.raven.seckill.repository.SeckillOrderRepository;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Repository;

@Primary
@Repository
@ConditionalOnProperty(name = "seckill.repository.mode", havingValue = "memory", matchIfMissing = true)
public class InMemorySeckillOrderRepository implements SeckillOrderRepository {

    private final Map<String, String> requestToOrder = new ConcurrentHashMap<>();
    private final Map<String, String> activityUserToOrder = new ConcurrentHashMap<>();

    @Override
    public boolean existsByRequestId(String requestId) {
        return requestToOrder.containsKey(requestId);
    }

    @Override
    public boolean existsByActivityIdAndUserId(Long activityId, Long userId) {
        return activityUserToOrder.containsKey(key(activityId, userId));
    }

    @Override
    public String createOrder(String requestId, Long activityId, Long goodsId, Long userId) {
        String orderNo = "SK" + UUID.randomUUID().toString().replace("-", "").substring(0, 16);
        requestToOrder.put(requestId, orderNo);
        activityUserToOrder.put(key(activityId, userId), orderNo);
        return orderNo;
    }

    @Override
    public Optional<String> findOrderNo(Long activityId, Long userId) {
        return Optional.ofNullable(activityUserToOrder.get(key(activityId, userId)));
    }

    private String key(Long activityId, Long userId) {
        return activityId + ":" + userId;
    }
}
