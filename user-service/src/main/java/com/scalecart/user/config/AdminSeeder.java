package com.scalecart.user.config;

import com.scalecart.user.domain.*;
import com.scalecart.user.repository.UserRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;
// Seeds an ADMIN only when ADMIN_EMAIL/ADMIN_PASSWORD env vars are provided. No default admin password exists in code.

@Configuration
public class AdminSeeder {
    @Bean ApplicationRunner seedAdmin(UserRepository users, PasswordEncoder encoder, @Value("${scalecart.admin.email:}") String email, @Value("${scalecart.admin.password:}") String password) {
        return args -> {
            if (email != null && !email.isBlank() && password != null && !password.isBlank() && !users.existsByEmail(email)) {
                users.save(new UserAccount(email, encoder.encode(password), "Admin", Role.ADMIN));
            }
        };
    }
}
