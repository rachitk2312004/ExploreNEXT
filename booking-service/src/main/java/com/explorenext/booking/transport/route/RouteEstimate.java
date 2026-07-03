package com.explorenext.booking.transport.route;

import java.math.BigDecimal;

/**
 * Provider-agnostic distance/time estimate for a transport route. Every transport
 * vertical (taxi, bus, car/bike rental with delivery) consumes this same shape.
 */
public record RouteEstimate(BigDecimal distanceKm, int durationMinutes, String provider) {
}
