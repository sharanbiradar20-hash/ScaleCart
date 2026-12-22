package com.scalecart.payment;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.persistence.autoconfigure.EntityScan;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;
// PaymentService is now an independently deployable service with its own database (scalecart_payment). It never reads another service's tables.

@SpringBootApplication(scanBasePackages = {"com.scalecart.common", "com.scalecart.payment"})
@EntityScan("com.scalecart.payment")
@EnableJpaRepositories("com.scalecart.payment")
public class PaymentServiceApplication {
    public static void main(String[] args) {
        SpringApplication.run(PaymentServiceApplication.class, args);
    }
}
