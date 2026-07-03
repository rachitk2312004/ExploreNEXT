package com.explorenext.booking.dto.response;

import com.explorenext.booking.enums.VehicleCategory;
import com.explorenext.booking.enums.VehicleStatus;
import com.explorenext.booking.transport.enums.FuelType;
import com.explorenext.booking.transport.enums.TransmissionType;
import lombok.*;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class VehicleResponse {
    private UUID id;
    private UUID operatorId;
    private String name;
    private String registrationNumber;
    private VehicleCategory category;
    private FuelType fuelType;
    private TransmissionType transmission;
    private int seats;
    private int luggageCapacity;
    private boolean airConditioning;
    private String color;
    private BigDecimal baseFare;
    private BigDecimal perKmRate;
    private BigDecimal perMinuteRate;
    private VehicleStatus status;
    private boolean visible;
    private String coverImageUrl;
    private List<PropertyImageResponse> images;
    private Instant createdAt;
    private Instant updatedAt;
}
