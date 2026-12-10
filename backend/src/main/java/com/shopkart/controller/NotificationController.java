
package com.shopkart.controller;

import com.shopkart.service.NotificationService;

import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/notifications")
public class NotificationController {

    private final NotificationService service;

    // Constructor injection
    public NotificationController(NotificationService service) {
        this.service = service;
    }

    // Get all user notifications
    @GetMapping
    public List<Map<String, Object>> notifications(
            Authentication auth
    ) {
        return service.notifications(auth.getName());
    }

    // Get unread notification count
    @GetMapping("/unread-count")
    public Map<String, Long> unreadCount(
            Authentication auth
    ) {
        return Map.of(
                "count",
                service.unreadCount(auth.getName())
        );
    }

    // Mark single notification as read
    @PatchMapping("/{id}/read")
    public Map<String, String> read(
            @PathVariable("id") long id,
            Authentication auth
    ) {
        service.markRead(id, auth.getName());

        return Map.of(
                "message",
                "Updated"
        );
    }

    // Mark all notifications as read
    @PatchMapping("/read-all")
    public Map<String, String> readAll(
            Authentication auth
    ) {
        service.markAllRead(auth.getName());

        return Map.of(
                "message",
                "Updated"
        );
    }
}
