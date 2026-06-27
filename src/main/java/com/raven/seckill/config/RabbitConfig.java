package com.raven.seckill.config;

import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.DirectExchange;
import org.springframework.amqp.core.Queue;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RabbitConfig {

    public static final String EXCHANGE = "seckill.exchange";
    public static final String ROUTING_KEY = "seckill.order.create";
    public static final String QUEUE = "seckill.order.queue";
    public static final String ORDER_CREATED_ROUTING_KEY = "seckill.order.created";
    public static final String ORDER_CREATED_QUEUE = "seckill.order.created.queue";
    public static final String DEAD_LETTER_QUEUE = "seckill.order.dlq";
    public static final String DEAD_LETTER_ROUTING_KEY = "seckill.order.dead";

    @Bean
    public DirectExchange seckillExchange() {
        return new DirectExchange(EXCHANGE, true, false);
    }

    @Bean
    public Queue seckillQueue() {
        return new Queue(QUEUE, true);
    }

    @Bean
    public Queue orderCreatedQueue() {
        return new Queue(ORDER_CREATED_QUEUE, true);
    }

    @Bean
    public Queue deadLetterQueue() {
        return new Queue(DEAD_LETTER_QUEUE, true);
    }

    @Bean
    public Binding seckillBinding() {
        return BindingBuilder.bind(seckillQueue()).to(seckillExchange()).with(ROUTING_KEY);
    }

    @Bean
    public Binding orderCreatedBinding() {
        return BindingBuilder.bind(orderCreatedQueue()).to(seckillExchange()).with(ORDER_CREATED_ROUTING_KEY);
    }

    @Bean
    public Binding deadLetterBinding() {
        return BindingBuilder.bind(deadLetterQueue()).to(seckillExchange()).with(DEAD_LETTER_ROUTING_KEY);
    }
}
