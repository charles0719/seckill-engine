package com.raven.seckill.domain;

import java.io.Serializable;

/**
 * 订单创建完成后的领域事件。
 * 这个事件不是入口秒杀请求，而是秒杀订单已经成功落库后的下游通知。
 */
public record OrderCreatedEvent(
        String orderNo,
        Long userId,
        Long activityId
) implements Serializable {
}
