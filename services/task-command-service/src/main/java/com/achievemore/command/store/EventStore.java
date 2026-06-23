package com.achievemore.command.store;

import com.achievemore.command.event.TaskEvent;
import com.achievemore.command.publish.EventPublisher;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Persists domain events and publishes them. Persisting and publishing happen
 * in the same transaction boundary so a task is never "half saved": if the DB
 * append fails on a concurrency clash, nothing is published.
 */
@Service
public class EventStore {

    private final EventRepository repository;
    private final EventPublisher publisher;
    private final ObjectMapper objectMapper;

    public EventStore(EventRepository repository, EventPublisher publisher, ObjectMapper objectMapper) {
        this.repository = repository;
        this.publisher = publisher;
        this.objectMapper = objectMapper;
    }

    /** Load the full event history for a task (used to rebuild aggregate state). */
    public List<StoredEvent> load(String aggregateId) {
        return repository.findByAggregateIdOrderBySequenceNoAsc(aggregateId);
    }

    public long currentVersion(String aggregateId) {
        return repository.countByAggregateId(aggregateId);
    }

    /**
     * Append a new event at the expected version. If another writer already
     * advanced the aggregate, the unique constraint rejects this insert and we
     * surface a ConcurrencyException instead of silently overwriting.
     */
    @Transactional
    public void append(String aggregateId, long expectedVersion, TaskEvent event) {
        long nextSequence = expectedVersion + 1;
        try {
            StoredEvent row = new StoredEvent(
                    aggregateId,
                    nextSequence,
                    event.type(),
                    objectMapper.writeValueAsString(event),
                    event.occurredAt()
            );
            repository.saveAndFlush(row);
        } catch (DataIntegrityViolationException e) {
            throw new ConcurrencyException(
                    "Task " + aggregateId + " was modified concurrently; please retry.");
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Could not serialize event", e);
        }
        // Published only after a successful, committed append.
        publisher.publish(aggregateId, event);
    }
}
