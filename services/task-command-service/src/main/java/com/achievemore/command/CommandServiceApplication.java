package com.achievemore.command;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * AchieveMore - Task Command Service.
 * The write side of a CQRS system. Every state change is captured as an
 * immutable domain event, persisted to an append-only event store, and then
 * published to Kafka for downstream read-model and notification services.
 */
@SpringBootApplication
public class CommandServiceApplication {
    public static void main(String[] args) {
        SpringApplication.run(CommandServiceApplication.class, args);
    }
}
