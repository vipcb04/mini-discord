package com.collab.messaging.api;

import com.collab.messaging.domain.MessagingDomainException;
import com.collab.shared.kernel.ApiResponse;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice(basePackages = "com.collab.messaging.api")
@Order(Ordered.HIGHEST_PRECEDENCE)
public class MessagingExceptionHandler {

    @ExceptionHandler(MessagingDomainException.class)
    public ResponseEntity<ApiResponse<Void>> handleDomainException(MessagingDomainException ex) {
        HttpStatus status = switch (ex.getCode()) {
            case "UNAUTHORIZED" -> HttpStatus.UNAUTHORIZED;
            case "FORBIDDEN", "USER_MUTED" -> HttpStatus.FORBIDDEN;
            case "MESSAGE_NOT_FOUND" -> HttpStatus.NOT_FOUND;
            case "SLOWMODE_ACTIVE" -> HttpStatus.TOO_MANY_REQUESTS;
            default -> HttpStatus.BAD_REQUEST;
        };
        return ResponseEntity.status(status).body(ApiResponse.error(ex.getMessage()));
    }
}
