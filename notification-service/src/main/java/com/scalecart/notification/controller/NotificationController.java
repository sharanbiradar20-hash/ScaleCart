package com.scalecart.notification.controller;

import com.scalecart.common.security.SecurityUtils;
import com.scalecart.notification.service.NotificationService;
import org.springframework.web.bind.annotation.*;
import java.util.*;

@RestController
@RequestMapping("/api/notifications")
public class NotificationController {
    private final NotificationService s;
    public NotificationController(NotificationService s) {
        this.s = s;
    }
    @GetMapping public List<Map<String, Object>>list() {
        return s.listForUser(SecurityUtils.currentUser().userId()).stream().map(n -> Map.<String, Object> of("id", n.getId(), "orderId", n.getOrderId(), "type", n.getType(), "message", n.getMessage(), "createdAt", n.getCreatedAt().toString())).toList();
    }
}
