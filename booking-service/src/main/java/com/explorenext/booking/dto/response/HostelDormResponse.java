package com.explorenext.booking.dto.response;

import com.explorenext.booking.enums.HostelGenderPolicy;
import lombok.*;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class HostelDormResponse {
    private UUID id;
    private UUID hostelId;
    private String name;
    private String description;
    private HostelGenderPolicy genderPolicy;
    private int capacity;
    private BigDecimal pricePerBed;
    private BigDecimal weekendPrice;
    private BigDecimal seasonalPrice;
    private BigDecimal discountPercent;
    private String currency;
    private int minStayNights;
    private Integer maxStayNights;
    private List<String> amenities;
    private boolean active;
    private boolean visible;
    private int bedCount;
    private List<HostelBedResponse> beds;
}
