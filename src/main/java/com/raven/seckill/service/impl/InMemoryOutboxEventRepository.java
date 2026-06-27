package com.raven.seckill.service.impl;

import com.raven.seckill.repository.OutboxEventRepository;
import java.util.ArrayList;
import java.util.List;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Repository;

@Primary
@Repository
@ConditionalOnProperty(name = "seckill.repository.mode", havingValue = "memory", matchIfMissing = true)
public class InMemoryOutboxEventRepository implements OutboxEventRepository {

    private static final Logger log = LoggerFactory.getLogger(InMemoryOutboxEventRepository.class);

    private final List<String> events = new ArrayList<>();

    @Override
    public void saveOrderCreatedEvent(String orderNo, Long userId, Long activityId) {
        String payload = "ORDER_CREATED:" + orderNo + ":" + userId + ":" + activityId;
        events.add(payload);
        log.info("outbox event stored, payload={}", payload);
    }
}
