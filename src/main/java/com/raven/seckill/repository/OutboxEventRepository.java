package com.raven.seckill.repository;

import java.util.List;

public interface OutboxEventRepository {

    void saveOrderCreatedEvent(String orderNo, Long userId, Long activityId);

    List<OutboxEvent> findPendingEvents(int limit);

    void markSent(Long eventId);

    void markFailed(Long eventId, String errorMessage);
}
