package com.explorenext.booking.dto.response;

import com.explorenext.booking.enums.HostelRoomType;
import lombok.*;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class HostelPrivateRoomResponse {
    private UUID id;
    private UUID hostelId;
    private String name;
    private String description;
    private HostelRoomType roomType;
    private int maxGuests;
    private BigDecimal basePrice;
    private BigDecimal weekendPrice;
    private BigDecimal seasonalPrice;
    private BigDecimal discountPercent;
    private String currency;
    private int minStayNights;
    private Integer maxStayNights;
    private List<String> amenities;
    private int quantity;
    private int availableQuantity;
    private boolean active;
    private boolean visible;
    private List<PropertyImageResponse> images;
}
