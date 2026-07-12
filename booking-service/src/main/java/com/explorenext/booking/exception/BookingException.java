package com.explorenext.booking.exception;

import lombok.Getter;
import org.springframework.http.HttpStatus;

@Getter
public class BookingException extends RuntimeException {
    private final HttpStatus status;
    private final String errorCode;

    public BookingException(String message, HttpStatus status) {
        this(message, status, null);
    }

    public BookingException(String message, HttpStatus status, String errorCode) {
        super(message);
        this.status = status;
        this.errorCode = errorCode;
    }
}
