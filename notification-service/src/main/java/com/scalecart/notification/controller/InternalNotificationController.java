package com.scalecart.notification.controller;

import com.scalecart.notification.service.NotificationService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.springframework.web.bind.annotation.*;
import java.util.Map;

@RestController
@RequestMapping("/api/internal/notifications")
public class InternalNotificationController {
    private final NotificationService s;
    public InternalNotificationController(NotificationService s) {
        this.s = s;
    }
    public record NotifyRequest(@NotNull Long userId, @NotNull Long orderId, @NotBlank String type, @NotBlank String message) {}
    @PostMapping public Map<String, Object> notifyUser(@Valid @RequestBody NotifyRequest r) {
        var n = s.notifyUser(r.userId(), r.orderId(), r.type(), r.message());
        return Map.of("id", n.getId(), "type", n.getType());
    }
}
