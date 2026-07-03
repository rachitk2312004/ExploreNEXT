package com.explorenext.booking.transport.rental;

import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

/** Pickup or return inspection record persisted as JSON on bookings. */
@Data
@Builder
public class Inspection {
    private Instant inspectedAt;
    private Integer odometer;
    private String fuelLevel;
    private String damageNotes;
    private List<String> photoUrls;
    private String inspectorNotes;
}
