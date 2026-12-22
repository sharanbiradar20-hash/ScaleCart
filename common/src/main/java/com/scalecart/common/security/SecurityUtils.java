package com.scalecart.common.security;

import org.springframework.security.core.context.SecurityContextHolder;
import com.scalecart.common.error.ApiException;

public final class SecurityUtils {
    private SecurityUtils() {}
    public static AuthPrincipal currentUser() {
        var a = SecurityContextHolder.getContext().getAuthentication();
        if (a == null || !(a.getPrincipal() instanceof AuthPrincipal p)) throw ApiException.unauthorized("Authentication required");
        return p;
    }
}
