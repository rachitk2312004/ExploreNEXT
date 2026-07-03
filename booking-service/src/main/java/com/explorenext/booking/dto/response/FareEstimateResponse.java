package com.explorenext.booking.dto.response;

import com.explorenext.booking.enums.RideServiceType;
import com.explorenext.booking.transport.fare.FareBreakdownResponse;
import lombok.*;

import java.util.UUID;

/** A complete fare quote: the resolved route, the priced vehicle, and the fare breakdown. */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class FareEstimateResponse {
    private UUID operatorId;
    private UUID vehicleId;
    private String vehicleName;
    private RideServiceType serviceType;
    private boolean nightRide;
    private RouteEstimateResponse route;
    private FareBreakdownResponse fare;
}
