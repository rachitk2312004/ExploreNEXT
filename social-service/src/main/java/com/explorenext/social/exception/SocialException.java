package com.explorenext.social.exception;

import lombok.Getter;
import org.springframework.http.HttpStatus;

@Getter
public class SocialException extends RuntimeException {
    private final HttpStatus status;
    private final String errorCode;

    public SocialException(String message, HttpStatus status) {
        this(message, status, null);
    }

    public SocialException(String message, HttpStatus status, String errorCode) {
        super(message);
        this.status = status;
        this.errorCode = errorCode;
    }
}
