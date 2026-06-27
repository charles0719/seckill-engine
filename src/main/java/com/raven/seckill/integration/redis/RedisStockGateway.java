package com.raven.seckill.integration.redis;

import java.util.List;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Component;

/**
 * Redis 门面层。
 * 把秒杀库存预扣、结果回写、失败回滚这类 Redis 操作集中收口，
 * 避免业务层直接拼各种 Key 和操作细节。
 */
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

    /**
     * 执行 Lua 原子预扣。
     * 一次脚本里同时完成：
     * 1. 校验是否重复下单
     * 2. 校验库存是否足够
     * 3. 预扣库存
     * 4. 记录用户与请求幂等痕迹
     */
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

    /**
     * 当 MQ 投递失败或下单失败时，回滚 Redis 预扣结果。
     */
    public void rollbackPreDeduct(Long activityId, Long userId, String requestId) {
        stringRedisTemplate.opsForValue().increment(stockKey(activityId));
        stringRedisTemplate.opsForSet().remove(userKey(activityId), userId.toString());
        stringRedisTemplate.opsForHash().delete(requestKey(activityId), requestId);
    }

    /**
     * 秒杀成功后把订单号写回 Redis，方便前端轮询结果。
     */
    public void markOrderResult(Long activityId, Long userId, String orderNo) {
        stringRedisTemplate.opsForHash().put(resultKey(activityId), userId.toString(), orderNo);
    }

    /**
     * 秒杀失败后写入失败原因，避免前端一直轮询排队中。
     */
    public void markFailed(Long activityId, Long userId, String reason) {
        stringRedisTemplate.opsForHash().put(resultKey(activityId), userId.toString(), "FAILED:" + reason);
    }

    /**
     * 查询用户当前秒杀结果。
     */
    public String queryResult(Long activityId, Long userId) {
        Object value = stringRedisTemplate.opsForHash().get(resultKey(activityId), userId.toString());
        return value == null ? null : value.toString();
    }

    /**
     * Redis 中的剩余库存 Key。
     */
    public static String stockKey(Long activityId) {
        return "seckill:stock:" + activityId;
    }

    /**
     * 已参与秒杀的用户集合 Key，用于用户级去重。
     */
    public static String userKey(Long activityId) {
        return "seckill:users:" + activityId;
    }

    /**
     * 请求幂等记录 Key，用于记录 requestId 是否已经处理过。
     */
    public static String requestKey(Long activityId) {
        return "seckill:requests:" + activityId;
    }

    /**
     * 秒杀结果 Key，前端轮询就是查这里。
     */
    public static String resultKey(Long activityId) {
        return "seckill:result:" + activityId;
    }
}
