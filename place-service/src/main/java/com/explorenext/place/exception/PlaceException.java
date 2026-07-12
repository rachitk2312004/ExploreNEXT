package com.explorenext.place.exception;

import lombok.Getter;
import org.springframework.http.HttpStatus;

@Getter
public class PlaceException extends RuntimeException {
    private final HttpStatus status;
    private final String errorCode;

    public PlaceException(String message, HttpStatus status) {
        this(message, status, null);
    }

    public PlaceException(String message, HttpStatus status, String errorCode) {
        super(message);
        this.status = status;
        this.errorCode = errorCode;
    }
}
