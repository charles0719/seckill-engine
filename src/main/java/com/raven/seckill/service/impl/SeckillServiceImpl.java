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

@Service
public class SeckillServiceImpl implements SeckillService {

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

    private boolean validPathToken(String pathToken) {
        return "dynamic-path-token".equals(pathToken);
    }

    private boolean validVerifyCode(String verifyCode) {
        return "7621".equals(verifyCode);
    }
}
