package com.raven.seckill.integration.mq;

import com.raven.seckill.config.RabbitConfig;
import com.raven.seckill.domain.OrderCreatedEvent;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;

/**
 * Outbox 事件生产者。
 * 专门负责把本地消息表里的业务事件投递到 MQ。
 */
@Component
public class OutboxEventProducer {

    private final RabbitTemplate rabbitTemplate;

    public OutboxEventProducer(RabbitTemplate rabbitTemplate) {
        this.rabbitTemplate = rabbitTemplate;
    }

    public void sendOrderCreated(OrderCreatedEvent event) {
        rabbitTemplate.convertAndSend(
                RabbitConfig.EXCHANGE,
                RabbitConfig.ORDER_CREATED_ROUTING_KEY,
                event
        );
    }
}
