package com.raven.seckill.domain;

import com.raven.seckill.domain.enums.SeckillStatus;

public record SeckillResult(
        SeckillStatus status,
        String message,
        String orderNo
) {

    public static SeckillResult accepted() {
        return new SeckillResult(SeckillStatus.ACCEPTED, "请求已受理，等待异步创建订单", null);
    }

    public static SeckillResult soldOut() {
        return new SeckillResult(SeckillStatus.SOLD_OUT, "库存不足，活动已售罄", null);
    }

    public static SeckillResult repeated() {
        return new SeckillResult(SeckillStatus.REPEATED, "请勿重复下单", null);
    }

    public static SeckillResult rejected(String message) {
        return new SeckillResult(SeckillStatus.REJECTED, message, null);
    }

    public static SeckillResult queueing() {
        return new SeckillResult(SeckillStatus.QUEUEING, "正在排队处理中", null);
    }

    public static SeckillResult success(String orderNo) {
        return new SeckillResult(SeckillStatus.SUCCESS, "秒杀成功", orderNo);
    }

    public static SeckillResult failed(String message) {
        return new SeckillResult(SeckillStatus.FAILED, message, null);
    }
}
