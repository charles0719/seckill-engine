package com.raven.seckill.service.impl;

import com.raven.seckill.repository.SeckillOrderRepository;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
@ConditionalOnProperty(name = "seckill.repository.mode", havingValue = "jdbc")
public class JdbcSeckillOrderRepository implements SeckillOrderRepository {

    private final JdbcTemplate jdbcTemplate;

    public JdbcSeckillOrderRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    public boolean existsByRequestId(String requestId) {
        String sql = "select count(1) from seckill_order where request_id = ?";
        Integer count = jdbcTemplate.queryForObject(sql, Integer.class, requestId);
        return count != null && count > 0;
    }

    @Override
    public boolean existsByActivityIdAndUserId(Long activityId, Long userId) {
        String sql = "select count(1) from seckill_order where activity_id = ? and user_id = ?";
        Integer count = jdbcTemplate.queryForObject(sql, Integer.class, activityId, userId);
        return count != null && count > 0;
    }

    @Override
    public String createOrder(String requestId, Long activityId, Long goodsId, Long userId) {
        String orderNo = "SK" + UUID.randomUUID().toString().replace("-", "").substring(0, 16);
        String sql = """
                insert into seckill_order(request_id, activity_id, goods_id, user_id, order_no, status)
                values (?, ?, ?, ?, ?, 1)
                """;
        jdbcTemplate.update(sql, requestId, activityId, goodsId, userId, orderNo);
        return orderNo;
    }

    @Override
    public Optional<String> findOrderNo(Long activityId, Long userId) {
        String sql = "select order_no from seckill_order where activity_id = ? and user_id = ?";
        List<String> orderNos = jdbcTemplate.query(
                sql,
                (rs, rowNum) -> rs.getString("order_no"),
                activityId,
                userId
        );
        return orderNos.stream().findFirst();
    }
}
