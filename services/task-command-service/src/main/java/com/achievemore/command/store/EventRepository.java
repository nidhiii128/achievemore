package com.achievemore.command.store;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface EventRepository extends JpaRepository<StoredEvent, Long> {

    /** All events for one task, in the order they happened. */
    List<StoredEvent> findByAggregateIdOrderBySequenceNoAsc(String aggregateId);

    /** Current version of an aggregate = number of events already stored. */
    long countByAggregateId(String aggregateId);

    boolean existsByAggregateId(String aggregateId);
}
