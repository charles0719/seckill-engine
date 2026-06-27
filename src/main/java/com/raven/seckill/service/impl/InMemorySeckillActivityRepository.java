package com.raven.seckill.service.impl;

import com.raven.seckill.repository.SeckillActivityRepository;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Repository;

@Primary
@Repository
@ConditionalOnProperty(name = "seckill.repository.mode", havingValue = "memory", matchIfMissing = true)
public class InMemorySeckillActivityRepository implements SeckillActivityRepository {

    private final Map<Long, AtomicInteger> stockMap = new ConcurrentHashMap<>();
    private final Map<Long, Long> goodsMap = new ConcurrentHashMap<>();

    public InMemorySeckillActivityRepository() {
        stockMap.put(1L, new AtomicInteger(100));
        goodsMap.put(1L, 10001L);
    }

    @Override
    public boolean deductStock(Long activityId) {
        AtomicInteger stock = stockMap.get(activityId);
        if (stock == null) {
            return false;
        }
        while (true) {
            int current = stock.get();
            if (current <= 0) {
                return false;
            }
            if (stock.compareAndSet(current, current - 1)) {
                return true;
            }
        }
    }

    @Override
    public Long findGoodsId(Long activityId) {
        return goodsMap.getOrDefault(activityId, 0L);
    }

    @Override
    public int countAvailableStock(Long activityId) {
        AtomicInteger stock = stockMap.get(activityId);
        return stock == null ? 0 : stock.get();
    }
}
