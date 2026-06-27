package com.raven.seckill.service.impl;

import com.raven.seckill.domain.SeckillOrderMessage;
import com.raven.seckill.domain.SeckillRequest;
import com.raven.seckill.domain.SeckillResult;
import com.raven.seckill.integration.mq.SeckillProducer;
import com.raven.seckill.integration.redis.RedisStockGateway;
import com.raven.seckill.repository.SeckillActivityRepository;
import com.raven.seckill.repository.SeckillOrderRepository;
import com.raven.seckill.service.SeckillService;
import java.time.LocalDateTime;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.stereotype.Service;

/**
 * 秒杀入口服务。
 * 负责接住用户请求，并在真正入库前完成一系列轻量校验和快速拦截。
 */
@Service
public class SeckillServiceImpl implements SeckillService {

    /**
     * 本地售罄标记。
     * 一旦某个活动被 Redis 判定为售罄，后续请求先在 JVM 内快速失败，减少 Redis 压力。
     */
    private final Map<Long, Boolean> localSoldOutMap = new ConcurrentHashMap<>();
    private final RedisStockGateway redisStockGateway;
    private final SeckillProducer seckillProducer;
    private final SeckillActivityRepository activityRepository;
    private final SeckillOrderRepository orderRepository;

    public SeckillServiceImpl(RedisStockGateway redisStockGateway,
                              SeckillProducer seckillProducer,
                              SeckillActivityRepository activityRepository,
                              SeckillOrderRepository orderRepository) {
        this.redisStockGateway = redisStockGateway;
        this.seckillProducer = seckillProducer;
        this.activityRepository = activityRepository;
        this.orderRepository = orderRepository;
    }

    @Override
    /**
     * 秒杀请求主入口：
     * 1. 校验动态路径和验证码
     * 2. 检查本地售罄标记
     * 3. 调用 Lua 在 Redis 做原子预扣
     * 4. 预扣成功后投递 MQ，交给消费端最终下单
     */
    public SeckillResult request(Long activityId, SeckillRequest request) {
        if (!validPathToken(request.pathToken())) {
            return SeckillResult.rejected("动态路径校验失败");
        }
        if (!validVerifyCode(request.verifyCode())) {
            return SeckillResult.rejected("验证码错误");
        }
        if (Boolean.TRUE.equals(localSoldOutMap.get(activityId))) {
            return SeckillResult.soldOut();
        }

        long luaResult = redisStockGateway.tryPreDeduct(activityId, request.userId(), request.requestId());
        if (luaResult == RedisStockGateway.LUA_SOLD_OUT) {
            localSoldOutMap.put(activityId, true);
            return SeckillResult.soldOut();
        }
        if (luaResult == RedisStockGateway.LUA_REPEATED) {
            return SeckillResult.repeated();
        }

        Long goodsId = activityRepository.findGoodsId(activityId);
        SeckillOrderMessage message = new SeckillOrderMessage(
                request.requestId(),
                activityId,
                goodsId,
                request.userId(),
                LocalDateTime.now()
        );
        try {
            seckillProducer.sendCreateOrder(message);
        } catch (RuntimeException ex) {
            redisStockGateway.rollbackPreDeduct(activityId, request.userId(), request.requestId());
            return SeckillResult.failed("消息投递失败，已回滚预扣库存");
        }
        return SeckillResult.accepted();
    }

    @Override
    /**
     * 查询秒杀结果。
     * 先查订单库，再查 Redis 结果缓存，兼顾准确性和查询性能。
     */
    public SeckillResult queryResult(Long activityId, Long userId) {
        return orderRepository.findOrderNo(activityId, userId)
                .map(SeckillResult::success)
                .orElseGet(() -> {
                    String redisResult = redisStockGateway.queryResult(activityId, userId);
                    if (redisResult == null) {
                        return SeckillResult.queueing();
                    }
                    if (redisResult.startsWith("FAILED:")) {
                        return SeckillResult.failed(redisResult.substring("FAILED:".length()));
                    }
                    return SeckillResult.success(redisResult);
                });
    }

    /**
     * 示例项目里把动态路径写死，真实项目一般会用短时令牌或签名校验。
     */
    private boolean validPathToken(String pathToken) {
        return "dynamic-path-token".equals(pathToken);
    }

    /**
     * 示例项目里把验证码写死，真实项目一般来自图形验证码或行为验证服务。
     */
    private boolean validVerifyCode(String verifyCode) {
        return "7621".equals(verifyCode);
    }
}
