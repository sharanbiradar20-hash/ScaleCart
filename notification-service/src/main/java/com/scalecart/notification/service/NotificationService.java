package com.scalecart.notification.service;

import com.scalecart.notification.domain.Notification;
import com.scalecart.notification.repository.NotificationRepository;
import org.slf4j.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;

@Service
public class NotificationService {
    private static final Logger log = LoggerFactory.getLogger(NotificationService.class);
    private final NotificationRepository repo;
    public NotificationService(NotificationRepository repo) {
        this.repo = repo;
    }
    @Transactional public Notification notifyUser(Long userId, Long orderId, String type, String message) {
        log.info("Notification user={} order={} type={} message={}", userId, orderId, type, message);
        return repo.save(new Notification(userId, orderId, type, message));
    }
    @Transactional(readOnly = true) public List<Notification> listForUser(Long userId) {
        return repo.findByUserIdOrderByIdDesc(userId);
    }
}
