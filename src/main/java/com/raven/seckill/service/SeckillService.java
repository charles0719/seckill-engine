package com.raven.seckill.service;

import com.raven.seckill.domain.SeckillRequest;
import com.raven.seckill.domain.SeckillResult;

public interface SeckillService {

    SeckillResult request(Long activityId, SeckillRequest request);

    SeckillResult queryResult(Long activityId, Long userId);
}
