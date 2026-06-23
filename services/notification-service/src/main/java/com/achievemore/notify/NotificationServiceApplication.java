package com.achievemore.notify;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * AchieveMore - Notification Service.
 * Consumes task events from Kafka and fans them out in real time to connected
 * browsers over Server-Sent Events (SSE). The subscriber registry is the
 * concurrency heart of the service: many web threads register/deregister
 * emitters while a Kafka consumer thread broadcasts to all of them.
 */
@SpringBootApplication
public class NotificationServiceApplication {
    public static void main(String[] args) {
        SpringApplication.run(NotificationServiceApplication.class, args);
    }
}
