package com.raven.seckill.domain;

import java.io.Serializable;
import java.time.LocalDateTime;

public record SeckillOrderMessage(
        String requestId,
        Long activityId,
        Long goodsId,
        Long userId,
        LocalDateTime requestTime
) implements Serializable {
}
