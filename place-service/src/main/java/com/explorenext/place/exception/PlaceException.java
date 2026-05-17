package com.explorenext.place.exception;

import lombok.Getter;
import org.springframework.http.HttpStatus;

@Getter
public class PlaceException extends RuntimeException {
    private final HttpStatus status;
    public PlaceException(String message, HttpStatus status) {
        super(message);
        this.status = status;
    }
}
