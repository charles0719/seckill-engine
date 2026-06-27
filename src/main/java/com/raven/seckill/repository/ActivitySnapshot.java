package com.raven.seckill.repository;

public record ActivitySnapshot(
        Long activityId,
        Long goodsId,
        int availableStock
) {
}
