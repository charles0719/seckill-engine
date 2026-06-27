package com.raven.seckill.service.impl;

import com.raven.seckill.domain.OrderCreatedEvent;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.springframework.stereotype.Component;

/**
 * 轻量 JSON 解析器。
 * 当前项目只解析 outbox_event 里固定结构的订单创建事件，避免额外引入 JSON 依赖演示噪音。
 */
@Component
public class SimpleJsonParser {

    private static final Pattern ORDER_NO_PATTERN = Pattern.compile("\"orderNo\"\\s*:\\s*\"([^\"]+)\"");
    private static final Pattern USER_ID_PATTERN = Pattern.compile("\"userId\"\\s*:\\s*(\\d+)");
    private static final Pattern ACTIVITY_ID_PATTERN = Pattern.compile("\"activityId\"\\s*:\\s*(\\d+)");

    public OrderCreatedEvent parseOrderCreatedEvent(String payload) {
        String orderNo = matchRequired(payload, ORDER_NO_PATTERN, "orderNo");
        Long userId = Long.valueOf(matchRequired(payload, USER_ID_PATTERN, "userId"));
        Long activityId = Long.valueOf(matchRequired(payload, ACTIVITY_ID_PATTERN, "activityId"));
        return new OrderCreatedEvent(orderNo, userId, activityId);
    }

    private String matchRequired(String payload, Pattern pattern, String fieldName) {
        Matcher matcher = pattern.matcher(payload);
        if (!matcher.find()) {
            throw new IllegalArgumentException("outbox payload missing field: " + fieldName);
        }
        return matcher.group(1);
    }
}
