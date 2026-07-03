package com.explorenext.booking.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.math.BigDecimal;
import java.util.List;

@Data
public class SuggestPlaceRequest {
    @NotBlank
    @Size(max = 255)
    private String name;
    private String address;
    @NotBlank
    @Size(max = 100)
    private String city;
    @Size(max = 100)
    private String state;
    @Size(max = 5000)
    private String description;
    @Positive
    private BigDecimal estimatedPrice;
    @Size(max = 20)
    private String contactNumber;
    private List<@NotBlank @Size(max = 500) String> images;
}
