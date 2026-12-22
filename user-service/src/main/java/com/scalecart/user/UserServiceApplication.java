package com.scalecart.user;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.persistence.autoconfigure.EntityScan;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;
// UserService is now an independently deployable service with its own database (scalecart_user). It never reads another service's tables.

@SpringBootApplication(scanBasePackages = {"com.scalecart.common", "com.scalecart.user"})
@EntityScan("com.scalecart.user")
@EnableJpaRepositories("com.scalecart.user")
public class UserServiceApplication {
    public static void main(String[] args) {
        SpringApplication.run(UserServiceApplication.class, args);
    }
}
