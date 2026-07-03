package com.explorenext.booking.dto.response;

import lombok.*;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class HotelRoomResponse {
    private UUID id;
    private UUID hotelId;
    private String name;
    private String category;
    private String description;
    private int adults;
    private int children;
    private int maxGuests;
    private int beds;
    private int bathrooms;
    private Integer areaSqft;
    private boolean smokingAllowed;
    private String currency;
    private BigDecimal basePrice;
    private BigDecimal weekendPrice;
    private BigDecimal seasonalPrice;
    private BigDecimal extraBedPrice;
    private BigDecimal extraGuestPrice;
    private BigDecimal securityDeposit;
    private BigDecimal discountPercent;
    private int quantity;
    private int availableQuantity;
    private int minStayNights;
    private Integer maxStayNights;
    private List<String> amenities;
    private boolean visible;
    private boolean active;
    private List<PropertyImageResponse> images;
}
