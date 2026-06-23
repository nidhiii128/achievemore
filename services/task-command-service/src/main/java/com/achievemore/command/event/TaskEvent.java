package com.achievemore.command.event;

import com.fasterxml.jackson.annotation.JsonSubTypes;
import com.fasterxml.jackson.annotation.JsonTypeInfo;

import java.time.Instant;

/**
 * Base type for all task domain events. Uses a sealed hierarchy so the compiler
 * guarantees every event type is handled. The @JsonTypeInfo annotation embeds an
 * "eventType" discriminator into the JSON so consumers can deserialize safely.
 */
@JsonTypeInfo(use = JsonTypeInfo.Id.NAME, property = "eventType")
@JsonSubTypes({
        @JsonSubTypes.Type(value = TaskCreated.class, name = "TaskCreated"),
        @JsonSubTypes.Type(value = TaskAssigned.class, name = "TaskAssigned"),
        @JsonSubTypes.Type(value = TaskCompleted.class, name = "TaskCompleted")
})
public sealed interface TaskEvent
        permits TaskCreated, TaskAssigned, TaskCompleted {

    String taskId();
    Instant occurredAt();

    /** Stable type name used as the persisted discriminator. */
    default String type() {
        return getClass().getSimpleName();
    }
}
