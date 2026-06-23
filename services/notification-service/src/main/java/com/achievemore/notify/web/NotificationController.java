package com.achievemore.notify.web;

import com.achievemore.notify.realtime.SubscriberRegistry;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.util.Map;

/**
 * SSE endpoint a browser subscribes to with:
 *   const es = new EventSource("http://localhost:8083/api/notifications/stream");
 *   es.addEventListener("task-notification", e => console.log(JSON.parse(e.data)));
 */
@RestController
@RequestMapping("/api/notifications")
public class NotificationController {

    private final SubscriberRegistry registry;

    public NotificationController(SubscriberRegistry registry) {
        this.registry = registry;
    }

    @GetMapping(value = "/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter stream() {
        return registry.register();
    }

    @GetMapping("/stats")
    public Map<String, Object> stats() {
        return Map.of(
                "activeConnections", registry.activeConnections(),
                "totalDelivered", registry.totalDelivered()
        );
    }
}
