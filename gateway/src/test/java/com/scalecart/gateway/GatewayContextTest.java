package com.scalecart.gateway;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.cloud.gateway.route.RouteLocator;
import org.springframework.test.context.ActiveProfiles;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("test")
class GatewayContextTest {
    @Autowired
    RouteLocator routes;

    @Test
    void routesAreConfigured() {
        var ids = routes.getRoutes().map(r -> r.getId()).collectList().block();
        assertNotNull(ids);
        assertTrue(
            ids.containsAll(List.of(
                "user-service",
                "product-service",
                "order-service",
                "inventory-service",
                "payment-service",
                "notification-service",
                "ai-assistant"
            )),
            ids.toString()
        );
    }
}
