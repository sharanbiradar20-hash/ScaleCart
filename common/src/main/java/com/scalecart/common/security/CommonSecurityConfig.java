package com.scalecart.common.security;

import org.springframework.context.annotation.*;
import org.springframework.http.HttpStatus;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.*;

@Configuration
@EnableMethodSecurity
public class CommonSecurityConfig {
    @Bean PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
    @Bean SecurityFilterChain filterChain(HttpSecurity http, JwtAuthFilter jwt, InternalApiKeyFilter internal) throws Exception {
        return http.csrf(c -> c.disable()).cors(c -> c.configurationSource(req -> {var cfg = new CorsConfiguration();cfg.setAllowedOriginPatterns(java.util.List.of("*"));cfg.setAllowedMethods(java.util.List.of("*"));cfg.setAllowedHeaders(java.util.List.of("*"));return cfg;})).sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS)).authorizeHttpRequests(a -> a.requestMatchers(org.springframework.http.HttpMethod.GET, "/api/products", "/api/products/**").permitAll().requestMatchers("/api/auth/**", "/api/internal/**", "/actuator/health", "/actuator/health/**", "/v3/api-docs/**", "/swagger-ui/**", "/swagger-ui.html", "/error").permitAll().anyRequest().authenticated()).exceptionHandling(e -> e.authenticationEntryPoint((req, res, ex) -> {res.setStatus(401);res.setContentType("application/json");res.getWriter().write("{\"timestamp\":\"" + java.time.Instant.now() + "\",\"status\":401,\"error\":\"Unauthorized\",\"message\":\"Authentication required\",\"path\":\"" + req.getRequestURI() + "\"}");})).addFilterBefore(internal, UsernamePasswordAuthenticationFilter.class).addFilterBefore(jwt, UsernamePasswordAuthenticationFilter.class).build();
    }
}
