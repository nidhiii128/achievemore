package com.achievemore.command.publish;

import com.achievemore.command.event.TaskEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

/**
 * Publishes domain events to Kafka. The aggregate id is used as the message key
 * so all events for one task land on the same partition and stay ordered.
 */
@Component
public class EventPublisher {

    private static final Logger log = LoggerFactory.getLogger(EventPublisher.class);

    private final KafkaTemplate<String, Object> kafkaTemplate;

    @Value("${achievemore.topics.task-events}")
    private String topic;

    public EventPublisher(KafkaTemplate<String, Object> kafkaTemplate) {
        this.kafkaTemplate = kafkaTemplate;
    }

    public void publish(String aggregateId, TaskEvent event) {
        kafkaTemplate.send(topic, aggregateId, event)
                .whenComplete((result, ex) -> {
                    if (ex != null) {
                        log.error("Failed to publish {} for task {}", event.type(), aggregateId, ex);
                    } else {
                        log.info("Published {} for task {}", event.type(), aggregateId);
                    }
                });
    }
}
