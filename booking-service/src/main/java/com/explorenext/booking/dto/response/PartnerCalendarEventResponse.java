package com.explorenext.booking.dto.response;

import lombok.*;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

/**
 * Normalized partner calendar event. Stay verticals use all-day local dates with
 * {@code endDate} exclusive (checkout / return morning). Timed events use Instant.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PartnerCalendarEventResponse {
    /** Stable id: {@code VERTICAL:uuid}. */
    private String id;
    private String vertical;
    private String title;
    private String status;
    /** True for hotel/hostel/house night stays. */
    private boolean allDay;
    /** Inclusive start date for all-day events (partner zone calendar date). */
    private LocalDate startDate;
    /** Exclusive end date for all-day events. */
    private LocalDate endDate;
    private Instant startAt;
    private Instant endAt;
    private UUID bookingId;
    private UUID tripId;
    private UUID resourceId;
    private String resourceName;
    /** Relative path into the partner web app when supported. */
    private String href;
}
