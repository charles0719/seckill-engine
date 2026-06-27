package com.raven.seckill.service;

import com.raven.seckill.domain.SeckillRequest;
import com.raven.seckill.domain.SeckillResult;

/**
 * 秒杀核心服务接口。
 * 对外只暴露两类能力：发起秒杀、查询秒杀结果。
 */
public interface SeckillService {

    /**
     * 发起一次秒杀请求。
     */
    SeckillResult request(Long activityId, SeckillRequest request);

    /**
     * 查询某个用户在某个活动下的秒杀结果。
     */
    SeckillResult queryResult(Long activityId, Long userId);
}
