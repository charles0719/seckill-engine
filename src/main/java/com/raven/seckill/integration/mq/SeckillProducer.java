package com.raven.seckill.integration.mq;

import com.raven.seckill.config.RabbitConfig;
import com.raven.seckill.domain.SeckillOrderMessage;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;

@Component
public class SeckillProducer {

    private final RabbitTemplate rabbitTemplate;

    public SeckillProducer(RabbitTemplate rabbitTemplate) {
        this.rabbitTemplate = rabbitTemplate;
    }

    public void sendCreateOrder(SeckillOrderMessage message) {
        rabbitTemplate.convertAndSend(RabbitConfig.EXCHANGE, RabbitConfig.ROUTING_KEY, message);
    }
}
