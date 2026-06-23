package com.achievemore.query;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * AchieveMore - Task Query Service.
 * The read side of CQRS. It owns no business logic: it simply consumes domain
 * events from Kafka and maintains denormalized projections optimized for fast
 * reads - a current task list and a chronological activity feed.
 */
@SpringBootApplication
public class QueryServiceApplication {
    public static void main(String[] args) {
        SpringApplication.run(QueryServiceApplication.class, args);
    }
}
