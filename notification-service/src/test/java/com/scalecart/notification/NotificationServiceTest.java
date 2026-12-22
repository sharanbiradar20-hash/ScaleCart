package com.scalecart.notification;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import com.scalecart.notification.service.NotificationService;
import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("test")
class NotificationServiceTest {
    @Autowired NotificationService notifications;
    @Test void logsAndListsOwnNotifications() {
        notifications.notifyUser(7L, 1L, "ORDER_CREATED", "created");
        notifications.notifyUser(7L, 1L, "ORDER_CONFIRMED", "confirmed");
        notifications.notifyUser(8L, 2L, "ORDER_CREATED", "other");
        assertEquals(2, notifications.listForUser(7L).size());
        assertEquals("ORDER_CONFIRMED", notifications.listForUser(7L).get(0).getType());
    }
}
