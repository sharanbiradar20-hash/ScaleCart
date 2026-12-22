package com.scalecart.inventory;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.persistence.autoconfigure.EntityScan;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;
// InventoryService is now an independently deployable service with its own database (scalecart_inventory). It never reads another service's tables.

@SpringBootApplication(scanBasePackages = {"com.scalecart.common", "com.scalecart.inventory"})
@EntityScan("com.scalecart.inventory")
@EnableJpaRepositories("com.scalecart.inventory")
public class InventoryServiceApplication {
    public static void main(String[] args) {
        SpringApplication.run(InventoryServiceApplication.class, args);
    }
}
