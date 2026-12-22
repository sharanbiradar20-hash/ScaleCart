package com.scalecart.notification;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import com.scalecart.common.event.*;
import com.scalecart.notification.saga.NotificationSagaConsumer;
import com.scalecart.notification.service.NotificationService;
import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("test")
class NotificationSagaDuplicateTest {
    @Autowired NotificationSagaConsumer saga;
    @Autowired NotificationService notifications;
    @Test void duplicateEventLogsOnlyOnce() {
        String json = EventJson.write(new Events.OrderConfirmed("evt-conf-55", 550L, 55L));
        saga.onConfirmed(json);
        saga.onConfirmed(json);
        assertEquals(1, notifications.listForUser(55L).size());
    }
}
