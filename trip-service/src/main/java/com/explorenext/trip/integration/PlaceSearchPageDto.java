package com.explorenext.trip.integration;

import lombok.Data;

import java.util.List;

@Data
public class PlaceSearchPageDto {
    private List<PlaceCardDto> content;
}
