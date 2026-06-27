package com.raven.seckill.integration.mq;

import com.raven.seckill.config.RabbitConfig;
import com.raven.seckill.domain.SeckillOrderMessage;
import com.raven.seckill.service.impl.SeckillAsyncOrderService;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

/**
 * 秒杀消息消费者。
 * 真正的数据库扣库存、创建订单都在消费端完成。
 */
@Component
public class SeckillConsumer {

    private final SeckillAsyncOrderService asyncOrderService;

    public SeckillConsumer(SeckillAsyncOrderService asyncOrderService) {
        this.asyncOrderService = asyncOrderService;
    }

    /**
     * 消费异步下单消息，进入最终库存扣减与订单落库流程。
     */
    @RabbitListener(queues = RabbitConfig.QUEUE)
    public void consume(SeckillOrderMessage message) {
        asyncOrderService.createOrder(message);
    }
}
