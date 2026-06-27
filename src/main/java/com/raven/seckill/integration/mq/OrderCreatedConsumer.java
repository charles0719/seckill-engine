package com.raven.seckill.integration.mq;

import com.raven.seckill.config.RabbitConfig;
import com.raven.seckill.domain.OrderCreatedEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

/**
 * 示例下游消费者。
 * 用来演示 outbox_event 派发出去之后，后续系统如何接收订单创建事件。
 */
@Component
public class OrderCreatedConsumer {

    private static final Logger log = LoggerFactory.getLogger(OrderCreatedConsumer.class);

    @RabbitListener(queues = RabbitConfig.ORDER_CREATED_QUEUE)
    public void consume(OrderCreatedEvent event) {
        log.info("received order created event, orderNo={}, userId={}, activityId={}",
                event.orderNo(), event.userId(), event.activityId());
    }
}
