package com.raven.seckill.integration.redis;

import java.util.List;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Component;

@Component
public class RedisStockGateway {

    public static final long LUA_ACCEPTED = 0L;
    public static final long LUA_SOLD_OUT = 1L;
    public static final long LUA_REPEATED = 2L;

    private final StringRedisTemplate stringRedisTemplate;
    private final DefaultRedisScript<Long> seckillPreDeductScript;

    public RedisStockGateway(StringRedisTemplate stringRedisTemplate,
                             DefaultRedisScript<Long> seckillPreDeductScript) {
        this.stringRedisTemplate = stringRedisTemplate;
        this.seckillPreDeductScript = seckillPreDeductScript;
    }

    public long tryPreDeduct(Long activityId, Long userId, String requestId) {
        String stockKey = stockKey(activityId);
        String userKey = userKey(activityId);
        String requestKey = requestKey(activityId);
        Long result = stringRedisTemplate.execute(
                seckillPreDeductScript,
                List.of(stockKey, userKey, requestKey),
                userId.toString(),
                requestId
        );
        return result == null ? LUA_SOLD_OUT : result;
    }

    public void rollbackPreDeduct(Long activityId, Long userId, String requestId) {
        stringRedisTemplate.opsForValue().increment(stockKey(activityId));
        stringRedisTemplate.opsForSet().remove(userKey(activityId), userId.toString());
        stringRedisTemplate.opsForHash().delete(requestKey(activityId), requestId);
    }

    public void markOrderResult(Long activityId, Long userId, String orderNo) {
        stringRedisTemplate.opsForHash().put(resultKey(activityId), userId.toString(), orderNo);
    }

    public void markFailed(Long activityId, Long userId, String reason) {
        stringRedisTemplate.opsForHash().put(resultKey(activityId), userId.toString(), "FAILED:" + reason);
    }

    public String queryResult(Long activityId, Long userId) {
        Object value = stringRedisTemplate.opsForHash().get(resultKey(activityId), userId.toString());
        return value == null ? null : value.toString();
    }

    public static String stockKey(Long activityId) {
        return "seckill:stock:" + activityId;
    }

    public static String userKey(Long activityId) {
        return "seckill:users:" + activityId;
    }

    public static String requestKey(Long activityId) {
        return "seckill:requests:" + activityId;
    }

    public static String resultKey(Long activityId) {
        return "seckill:result:" + activityId;
    }
}
