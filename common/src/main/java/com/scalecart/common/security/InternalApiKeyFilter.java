package com.scalecart.common.security;

import jakarta.servlet.*;
import jakarta.servlet.http.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import java.io.IOException;
// Service-to-service calls under /api/internal/** must carry the shared INTERNAL_API_KEY. User JWTs are not forwarded between services.

@Component
public class InternalApiKeyFilter extends OncePerRequestFilter {
    private final String apiKey;
    public InternalApiKeyFilter(@Value("${scalecart.internal.api-key:}") String apiKey) {
        this.apiKey = apiKey;
    }
    protected void doFilterInternal(HttpServletRequest req, HttpServletResponse res, FilterChain chain) throws ServletException, IOException {
        if (req.getRequestURI().startsWith("/api/internal/")) {
            String provided = req.getHeader("X-Internal-Key");
            if (apiKey == null || apiKey.isBlank() || !apiKey.equals(provided)) {
                res.setStatus(401);
                res.setContentType("application/json");
                res.getWriter().write("{\"timestamp\":\"" + java.time.Instant.now() + "\",\"status\":401,\"error\":\"Unauthorized\",\"message\":\"Invalid internal API key\",\"path\":\"" + req.getRequestURI() + "\"}");
                return;
            }
        }
        chain.doFilter(req, res);
    }
}
