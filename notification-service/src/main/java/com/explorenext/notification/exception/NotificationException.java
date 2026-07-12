package com.explorenext.notification.exception;

import lombok.Getter;
import org.springframework.http.HttpStatus;

@Getter
public class NotificationException extends RuntimeException {
    private final HttpStatus status;
    private final String errorCode;

    public NotificationException(String message, HttpStatus status) {
        this(message, status, null);
    }

    public NotificationException(String message, HttpStatus status, String errorCode) {
        super(message);
        this.status = status;
        this.errorCode = errorCode;
    }
}
