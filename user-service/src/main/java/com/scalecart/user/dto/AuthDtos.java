package com.scalecart.user.dto;

import jakarta.validation.constraints.*;

public class AuthDtos {
    public record SignupRequest(@Email @NotBlank String email, @Size(min = 6, max = 100) String password, @NotBlank String fullName) {}
    public record LoginRequest(@Email @NotBlank String email, @NotBlank String password) {}
    public record AuthResponse(String token, String email, String role) {}
    public record UserResponse(Long id, String email, String fullName, String role) {}
}
