package com.scalecart.order;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.persistence.autoconfigure.EntityScan;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;
// OrderService is now an independently deployable service with its own database (scalecart_order). It never reads another service's tables.

@SpringBootApplication(scanBasePackages = {"com.scalecart.common", "com.scalecart.order"})
@EntityScan("com.scalecart.order")
@EnableJpaRepositories("com.scalecart.order")
public class OrderServiceApplication {
    public static void main(String[] args) {
        SpringApplication.run(OrderServiceApplication.class, args);
    }
}
