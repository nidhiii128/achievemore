package com.achievemore.notify.consume;

import com.achievemore.notify.realtime.SubscriberRegistry;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

import java.util.Map;

/**
 * Bridges Kafka -> SSE. Each consumed task event is turned into a lightweight
 * notification payload and broadcast to all connected browsers in real time.
 */
@Component
public class NotificationListener {

    private static final Logger log = LoggerFactory.getLogger(NotificationListener.class);

    private final SubscriberRegistry registry;

    public NotificationListener(SubscriberRegistry registry) {
        this.registry = registry;
    }

    @KafkaListener(topics = "task-events", groupId = "notification-service")
    public void on(NotificationMessage event) {
        log.info("Broadcasting {} for task {}", event.eventType(), event.taskId());
        registry.broadcast("task-notification", Map.of(
                "taskId", event.taskId(),
                "eventType", event.eventType(),
                "headline", event.toHeadline(),
                "occurredAt", String.valueOf(event.occurredAt())
        ));
    }
}
