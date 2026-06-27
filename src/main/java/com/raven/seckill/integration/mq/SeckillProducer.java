package com.raven.seckill.integration.mq;

import com.raven.seckill.config.RabbitConfig;
import com.raven.seckill.domain.SeckillOrderMessage;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;

/**
 * 秒杀消息生产者。
 * 入口层只负责把“创建订单请求”投递到 MQ，不直接打数据库。
 */
@Component
public class SeckillProducer {

    private final RabbitTemplate rabbitTemplate;

    public SeckillProducer(RabbitTemplate rabbitTemplate) {
        this.rabbitTemplate = rabbitTemplate;
    }

    /**
     * 发送异步下单消息。
     */
    public void sendCreateOrder(SeckillOrderMessage message) {
        rabbitTemplate.convertAndSend(RabbitConfig.EXCHANGE, RabbitConfig.ROUTING_KEY, message);
    }
}
