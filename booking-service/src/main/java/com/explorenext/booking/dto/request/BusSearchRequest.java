package com.explorenext.booking.dto.request;

import com.explorenext.booking.enums.BusType;
import com.explorenext.booking.enums.SeatClass;
import jakarta.validation.constraints.*;
import lombok.*;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class BusSearchRequest {
    @Size(max = 255)
    private String origin;
    @Size(max = 255)
    private String destination;
    private LocalDate travelDate;
    private BusType busType;
    private List<String> amenities;
    @DecimalMin("0.0")
    private java.math.BigDecimal maxPrice;
    @Size(max = 5)
    private String departureAfter;
    @Size(max = 5)
    private String arrivalBefore;
    @Min(1)
    private int minSeats;
    @Size(max = 30)
    private String sort;
    @Min(0)
    private int page;
    @Min(1) @Max(50)
    private int size;
}
