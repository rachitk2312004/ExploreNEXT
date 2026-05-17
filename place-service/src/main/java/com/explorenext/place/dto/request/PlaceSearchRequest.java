package com.explorenext.place.dto.request;

import lombok.Data;

import java.util.List;
import java.util.UUID;

@Data
public class PlaceSearchRequest {
    private List<UUID> ids;
    private String city;
    private String q;
    private List<String> categories;
    private Double lat;
    private Double lng;
    private Double radiusKm;
    private Double minRating;
    private Boolean freeOnly;
    private Boolean familyFriendly;
    private int page = 0;
    private int size = 20;
}
