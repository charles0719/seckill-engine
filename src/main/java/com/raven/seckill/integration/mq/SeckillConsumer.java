package com.raven.seckill.integration.mq;

import com.raven.seckill.config.RabbitConfig;
import com.raven.seckill.domain.SeckillOrderMessage;
import com.raven.seckill.service.impl.SeckillAsyncOrderService;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

@Component
public class SeckillConsumer {

    private final SeckillAsyncOrderService asyncOrderService;

    public SeckillConsumer(SeckillAsyncOrderService asyncOrderService) {
        this.asyncOrderService = asyncOrderService;
    }

    @RabbitListener(queues = RabbitConfig.QUEUE)
    public void consume(SeckillOrderMessage message) {
        asyncOrderService.createOrder(message);
    }
}
