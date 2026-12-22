package com.scalecart.product;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.persistence.autoconfigure.EntityScan;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;
// ProductService is now an independently deployable service with its own database (scalecart_product). It never reads another service's tables.

@SpringBootApplication(scanBasePackages = {"com.scalecart.common", "com.scalecart.product"})
@EntityScan("com.scalecart.product")
@EnableJpaRepositories("com.scalecart.product")
public class ProductServiceApplication {
    public static void main(String[] args) {
        SpringApplication.run(ProductServiceApplication.class, args);
    }
}
