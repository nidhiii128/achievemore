package com.achievemore.notify.realtime;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Thread-safe registry of active SSE connections.
 *
 * Concurrency model:
 *  - Web request threads call {@link #register()} and clean up via callbacks.
 *  - A Kafka consumer thread calls {@link #broadcast} for every event.
 * A ConcurrentHashMap-backed set lets these proceed without locking. Dead
 * emitters (closed tabs, network drops) are detected on send and removed, so
 * the registry self-heals instead of leaking connections.
 */
@Component
public class SubscriberRegistry {

    private static final Logger log = LoggerFactory.getLogger(SubscriberRegistry.class);

    private final Set<SseEmitter> emitters = ConcurrentHashMap.newKeySet();
    private final AtomicLong totalDelivered = new AtomicLong();

    /** Default 30-minute timeout; the browser's EventSource auto-reconnects. */
    public SseEmitter register() {
        SseEmitter emitter = new SseEmitter(30 * 60 * 1000L);
        emitters.add(emitter);

        // Remove on any terminal condition so we never broadcast to a dead client.
        emitter.onCompletion(() -> emitters.remove(emitter));
        emitter.onTimeout(() -> { emitter.complete(); emitters.remove(emitter); });
        emitter.onError(e -> emitters.remove(emitter));

        log.info("Subscriber registered. Active connections: {}", emitters.size());
        return emitter;
    }

    /** Push an event to every connected subscriber. */
    public void broadcast(String eventName, Object payload) {
        for (SseEmitter emitter : emitters) {
            try {
                emitter.send(SseEmitter.event().name(eventName).data(payload));
                totalDelivered.incrementAndGet();
            } catch (IOException | IllegalStateException ex) {
                // Client went away mid-send: drop it and keep serving the rest.
                emitters.remove(emitter);
            }
        }
    }

    public int activeConnections() { return emitters.size(); }
    public long totalDelivered()   { return totalDelivered.get(); }
}
