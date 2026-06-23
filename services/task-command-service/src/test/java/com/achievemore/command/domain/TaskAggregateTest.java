package com.achievemore.command.domain;

import com.achievemore.command.event.*;
import com.achievemore.command.store.StoredEvent;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.json.JsonMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class TaskAggregateTest {

    private final ObjectMapper mapper = JsonMapper.builder()
            .addModule(new JavaTimeModule())
            .build();

    private StoredEvent row(long seq, TaskEvent e) throws Exception {
        return new StoredEvent(e.taskId(), seq, e.type(),
                mapper.writeValueAsString(e), e.occurredAt());
    }

    @Test
    void replaysToCompletedState() throws Exception {
        String id = "t-1";
        List<StoredEvent> history = List.of(
                row(1, new TaskCreated(id, "Ship release", "v1", "alice", Instant.now())),
                row(2, new TaskAssigned(id, "bob", Instant.now())),
                row(3, new TaskCompleted(id, "bob", Instant.now()))
        );

        TaskAggregate agg = TaskAggregate.replay(history, mapper);

        assertTrue(agg.exists());
        assertEquals(TaskStatus.COMPLETED, agg.status());
        assertEquals("bob", agg.assignee());
        assertEquals(3, agg.version());
    }

    @Test
    void unknownTaskDoesNotExist() {
        TaskAggregate agg = TaskAggregate.replay(List.of(), mapper);
        assertFalse(agg.exists());
    }
}
