package com.scalecart.common.error;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.*;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.*;
import java.util.*;

@RestControllerAdvice
public class GlobalExceptionHandler {
    private static final org.slf4j.Logger log = org.slf4j.LoggerFactory.getLogger(GlobalExceptionHandler.class);
    @ExceptionHandler(ApiException.class) ResponseEntity<ApiError> api(ApiException e, HttpServletRequest r) {
        return body(e.status(), e.getMessage(), r, null);
    }
    @ExceptionHandler(MethodArgumentNotValidException.class) ResponseEntity<ApiError> val(MethodArgumentNotValidException e, HttpServletRequest r) {
        Map<String, String> fe = new HashMap<>();
        e.getBindingResult().getFieldErrors().forEach(f -> fe.put(f.getField(), f.getDefaultMessage()));
        return body(HttpStatus.BAD_REQUEST, "Validation failed", r, fe);
    }
    @ExceptionHandler(AccessDeniedException.class) ResponseEntity<ApiError> denied(AccessDeniedException e, HttpServletRequest r) {
        return body(HttpStatus.FORBIDDEN, "Access denied", r, null);
    }
    @ExceptionHandler(Exception.class) ResponseEntity<ApiError> other(Exception e, HttpServletRequest r) {
        log.error("Unhandled error on {}", r.getRequestURI(), e);
        return body(HttpStatus.INTERNAL_SERVER_ERROR, "Internal server error", r, null);
    }
    private ResponseEntity<ApiError> body(HttpStatus s, String m, HttpServletRequest r, Map<String, String> fe) {
        return ResponseEntity.status(s).body(new ApiError(java.time.Instant.now(), s.value(), s.getReasonPhrase(), m, r.getRequestURI(), fe));
    }
}
