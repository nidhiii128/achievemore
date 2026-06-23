package com.achievemore.command.store;

import jakarta.persistence.*;

import java.time.Instant;

/**
 * One immutable row per domain event - the append-only event store.
 * The unique constraint on (aggregateId, sequenceNo) gives us optimistic
 * concurrency: two writers racing on the same task cannot both append
 * sequence N, so the second insert fails and we reject the stale command.
 */
@Entity
@Table(
        name = "stored_events",
        uniqueConstraints = @UniqueConstraint(
                name = "uq_aggregate_sequence",
                columnNames = {"aggregate_id", "sequence_no"}
        )
)
public class StoredEvent {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "aggregate_id", nullable = false)
    private String aggregateId;

    @Column(name = "sequence_no", nullable = false)
    private long sequenceNo;

    @Column(name = "event_type", nullable = false)
    private String eventType;

    @Column(name = "payload", nullable = false, columnDefinition = "text")
    private String payload;

    @Column(name = "occurred_at", nullable = false)
    private Instant occurredAt;

    protected StoredEvent() { }

    public StoredEvent(String aggregateId, long sequenceNo, String eventType,
                       String payload, Instant occurredAt) {
        this.aggregateId = aggregateId;
        this.sequenceNo = sequenceNo;
        this.eventType = eventType;
        this.payload = payload;
        this.occurredAt = occurredAt;
    }

    public Long getId() { return id; }
    public String getAggregateId() { return aggregateId; }
    public long getSequenceNo() { return sequenceNo; }
    public String getEventType() { return eventType; }
    public String getPayload() { return payload; }
    public Instant getOccurredAt() { return occurredAt; }
}
