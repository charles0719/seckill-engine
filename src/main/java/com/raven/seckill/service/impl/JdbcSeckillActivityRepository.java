package com.raven.seckill.service.impl;

import com.raven.seckill.repository.ActivitySnapshot;
import com.raven.seckill.repository.SeckillActivityRepository;
import java.sql.ResultSet;
import java.sql.SQLException;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

@Repository
@ConditionalOnProperty(name = "seckill.repository.mode", havingValue = "jdbc")
public class JdbcSeckillActivityRepository implements SeckillActivityRepository {

    private static final RowMapper<ActivitySnapshot> SNAPSHOT_ROW_MAPPER = new RowMapper<>() {
        @Override
        public ActivitySnapshot mapRow(ResultSet rs, int rowNum) throws SQLException {
            return new ActivitySnapshot(
                    rs.getLong("id"),
                    rs.getLong("goods_id"),
                    rs.getInt("available_stock")
            );
        }
    };

    private final JdbcTemplate jdbcTemplate;

    public JdbcSeckillActivityRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    public boolean deductStock(Long activityId) {
        String sql = """
                update seckill_activity
                set available_stock = available_stock - 1,
                    version = version + 1
                where id = ?
                  and status = 1
                  and available_stock > 0
                """;
        return jdbcTemplate.update(sql, activityId) > 0;
    }

    @Override
    public Long findGoodsId(Long activityId) {
        String sql = "select goods_id from seckill_activity where id = ?";
        return jdbcTemplate.queryForObject(sql, Long.class, activityId);
    }

    @Override
    public int countAvailableStock(Long activityId) {
        String sql = "select available_stock from seckill_activity where id = ?";
        Integer value = jdbcTemplate.queryForObject(sql, Integer.class, activityId);
        return value == null ? 0 : value;
    }

    public ActivitySnapshot findSnapshot(Long activityId) {
        String sql = "select id, goods_id, available_stock from seckill_activity where id = ?";
        return jdbcTemplate.queryForObject(sql, SNAPSHOT_ROW_MAPPER, activityId);
    }
}
