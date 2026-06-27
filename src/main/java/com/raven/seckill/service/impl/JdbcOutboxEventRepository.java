package com.raven.seckill.service.impl;

import com.raven.seckill.repository.OutboxEvent;
import com.raven.seckill.repository.OutboxEventRepository;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

/**
 * Outbox 本地消息表仓储。
 * 在订单事务里先把业务事件写入 MySQL，后续再由独立任务异步投递。
 */
@Repository
public class JdbcOutboxEventRepository implements OutboxEventRepository {

    private static final RowMapper<OutboxEvent> OUTBOX_EVENT_ROW_MAPPER = new RowMapper<>() {
        @Override
        public OutboxEvent mapRow(ResultSet rs, int rowNum) throws SQLException {
            return new OutboxEvent(
                    rs.getLong("id"),
                    rs.getString("aggregate_type"),
                    rs.getString("aggregate_id"),
                    rs.getString("event_type"),
                    rs.getString("payload")
            );
        }
    };

    private final JdbcTemplate jdbcTemplate;

    public JdbcOutboxEventRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    /**
     * 把“订单已创建”事件写入 outbox_event。
     * 这里不直接依赖外部 MQ 是否瞬时可用，而是先把事件可靠落本地库。
     */
    public void saveOrderCreatedEvent(String orderNo, Long userId, Long activityId) {
        String sql = """
                insert into outbox_event(aggregate_type, aggregate_id, event_type, payload, status)
                values (?, ?, ?, json_object('orderNo', ?, 'userId', ?, 'activityId', ?), 0)
                """;
        jdbcTemplate.update(sql, "SECKILL_ORDER", orderNo, "ORDER_CREATED", orderNo, userId, activityId);
    }

    @Override
    public List<OutboxEvent> findPendingEvents(int limit) {
        String sql = """
                select id, aggregate_type, aggregate_id, event_type, cast(payload as char) as payload
                from outbox_event
                where status = 0
                order by id asc
                limit ?
                """;
        return jdbcTemplate.query(sql, OUTBOX_EVENT_ROW_MAPPER, limit);
    }

    @Override
    public void markSent(Long eventId) {
        String sql = "update outbox_event set status = 1 where id = ?";
        jdbcTemplate.update(sql, eventId);
    }

    @Override
    public void markFailed(Long eventId, String errorMessage) {
        String sql = "update outbox_event set status = 2 where id = ?";
        jdbcTemplate.update(sql, eventId);
    }
}
