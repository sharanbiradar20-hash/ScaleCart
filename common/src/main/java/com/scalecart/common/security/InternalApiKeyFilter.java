package com.scalecart.common.security;

import jakarta.servlet.*;
import jakarta.servlet.http.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

// Service-to-service calls under /api/internal/** must carry the shared INTERNAL_API_KEY. User JWTs are not forwarded between services.
@Component
public class InternalApiKeyFilter extends OncePerRequestFilter {
    private final String apiKey;

    public InternalApiKeyFilter(@Value("${scalecart.internal.api-key:}") String apiKey) {
        this.apiKey = apiKey;
    }

    protected void doFilterInternal(HttpServletRequest req, HttpServletResponse res, FilterChain chain)
            throws ServletException, IOException {
        if (req.getRequestURI().startsWith("/api/internal/")) {
            String provided = req.getHeader("X-Internal-Key");
            boolean valid = apiKey != null
                && !apiKey.isBlank()
                && provided != null
                && MessageDigest.isEqual(
                    apiKey.getBytes(StandardCharsets.UTF_8),
                    provided.getBytes(StandardCharsets.UTF_8)
                );
            if (!valid) {
                JsonErrorWriter.write(res, 401, "Unauthorized", "Invalid internal API key", req.getRequestURI());
                return;
            }
        }
        chain.doFilter(req, res);
    }
}
