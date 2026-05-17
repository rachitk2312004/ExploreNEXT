package com.explorenext.trip.exception;

import lombok.Getter;
import org.springframework.http.HttpStatus;

@Getter
public class TripException extends RuntimeException {
    private final HttpStatus status;

    public TripException(String message, HttpStatus status) {
        super(message);
        this.status = status;
    }
}
