package com.raven.seckill.repository;

/**
 * Outbox 事件快照。
 * 表示已经落到本地消息表，但还需要异步派发的业务事件。
 */
public record OutboxEvent(
        Long id,
        String aggregateType,
        String aggregateId,
        String eventType,
        String payload
) {
}
