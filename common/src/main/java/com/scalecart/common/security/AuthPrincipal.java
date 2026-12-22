package com.scalecart.common.security;

public record AuthPrincipal(long userId, String email, String role) {}
