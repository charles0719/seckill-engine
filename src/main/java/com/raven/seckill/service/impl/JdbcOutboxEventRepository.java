package com.raven.seckill.service.impl;

import com.raven.seckill.repository.OutboxEventRepository;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
@ConditionalOnProperty(name = "seckill.repository.mode", havingValue = "jdbc")
public class JdbcOutboxEventRepository implements OutboxEventRepository {

    private final JdbcTemplate jdbcTemplate;

    public JdbcOutboxEventRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    public void saveOrderCreatedEvent(String orderNo, Long userId, Long activityId) {
        String sql = """
                insert into outbox_event(aggregate_type, aggregate_id, event_type, payload, status)
                values (?, ?, ?, json_object('orderNo', ?, 'userId', ?, 'activityId', ?), 0)
                """;
        jdbcTemplate.update(sql, "SECKILL_ORDER", orderNo, "ORDER_CREATED", orderNo, userId, activityId);
    }
}
