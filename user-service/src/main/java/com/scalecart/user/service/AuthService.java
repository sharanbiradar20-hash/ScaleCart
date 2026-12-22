package com.scalecart.user.service;

import com.scalecart.common.error.ApiException;
import com.scalecart.common.security.JwtUtil;
import com.scalecart.user.domain.*;
import com.scalecart.user.dto.AuthDtos.*;
import com.scalecart.user.repository.UserRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {
    private final UserRepository users;
    private final PasswordEncoder encoder;
    private final JwtUtil jwt;
    public AuthService(UserRepository users, PasswordEncoder encoder, JwtUtil jwt) {
        this.users = users;
        this.encoder = encoder;
        this.jwt = jwt;
    }
    // Public signup always creates CUSTOMER. ADMIN accounts are seeded only from env vars (see AdminSeeder), never via a public request field.
    @Transactional public AuthResponse signup(SignupRequest r) {
        if (users.existsByEmail(r.email())) throw ApiException.conflict("Email already registered");
        UserAccount u = users.save(new UserAccount(r.email(), encoder.encode(r.password()), r.fullName(), Role.CUSTOMER));
        return new AuthResponse(jwt.generate(u.getId(), u.getEmail(), u.getRole().name()), u.getEmail(), u.getRole().name());
    }
    public AuthResponse login(LoginRequest r) {
        UserAccount u = users.findByEmail(r.email()).orElseThrow(() -> ApiException.unauthorized("Invalid email or password"));
        if (!encoder.matches(r.password(), u.getPasswordHash())) throw ApiException.unauthorized("Invalid email or password");
        return new AuthResponse(jwt.generate(u.getId(), u.getEmail(), u.getRole().name()), u.getEmail(), u.getRole().name());
    }
    public UserResponse me(long id) {
        UserAccount u = users.findById(id).orElseThrow(() -> ApiException.notFound("User not found"));
        return toResponse(u);
    }
    public java.util.List<UserResponse> listUsers() {
        return users.findAll().stream().map(this::toResponse).toList();
    }
    public UserResponse toResponse(UserAccount u) {
        return new UserResponse(u.getId(), u.getEmail(), u.getFullName(), u.getRole().name());
    }
}
