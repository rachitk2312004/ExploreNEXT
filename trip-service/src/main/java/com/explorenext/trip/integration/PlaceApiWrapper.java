package com.explorenext.trip.integration;

import lombok.Data;

@Data
public class PlaceApiWrapper<T> {
    private boolean success;
    private T data;
}
