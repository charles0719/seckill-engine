package com.raven.seckill.service.impl;

import com.raven.seckill.domain.OrderCreatedEvent;
import com.raven.seckill.integration.mq.OutboxEventProducer;
import com.raven.seckill.repository.OutboxEvent;
import com.raven.seckill.repository.OutboxEventRepository;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

/**
 * Outbox 派发服务。
 * 定时扫描本地消息表，把未发送事件真正投递到 MQ，然后更新发送状态。
 */
@Service
public class OutboxDispatcherService {

    private static final Logger log = LoggerFactory.getLogger(OutboxDispatcherService.class);

    private final OutboxEventRepository outboxEventRepository;
    private final OutboxEventProducer outboxEventProducer;
    private final SimpleJsonParser simpleJsonParser;

    public OutboxDispatcherService(OutboxEventRepository outboxEventRepository,
                                   OutboxEventProducer outboxEventProducer,
                                   SimpleJsonParser simpleJsonParser) {
        this.outboxEventRepository = outboxEventRepository;
        this.outboxEventProducer = outboxEventProducer;
        this.simpleJsonParser = simpleJsonParser;
    }

    /**
     * 每 5 秒扫描一次待发送事件。
     */
    @Scheduled(fixedDelay = 5000)
    public void dispatchPendingEvents() {
        List<OutboxEvent> events = outboxEventRepository.findPendingEvents(20);
        for (OutboxEvent event : events) {
            try {
                if (!"ORDER_CREATED".equals(event.eventType())) {
                    outboxEventRepository.markFailed(event.id(), "unsupported-event-type");
                    continue;
                }
                OrderCreatedEvent orderCreatedEvent = simpleJsonParser.parseOrderCreatedEvent(event.payload());
                outboxEventProducer.sendOrderCreated(orderCreatedEvent);
                outboxEventRepository.markSent(event.id());
            } catch (RuntimeException ex) {
                outboxEventRepository.markFailed(event.id(), ex.getMessage());
                log.error("dispatch outbox event failed, eventId={}", event.id(), ex);
            }
        }
    }
}
