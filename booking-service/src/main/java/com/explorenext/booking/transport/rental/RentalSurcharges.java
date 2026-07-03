package com.explorenext.booking.transport.rental;

import lombok.Builder;

import java.math.BigDecimal;

/**
 * Optional add-on charges shared by bike and car rental (airport, insurance).
 * Bike verticals pass {@link #none()}; car uses airport/insurance amounts.
 */
@Builder
public record RentalSurcharges(
        BigDecimal airportPickup,
        BigDecimal airportReturn,
        BigDecimal insurance) {

    public static RentalSurcharges none() {
        return new RentalSurcharges(BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO);
    }

    public BigDecimal total() {
        return nz(airportPickup).add(nz(airportReturn)).add(nz(insurance));
    }

    private static BigDecimal nz(BigDecimal v) {
        return v == null ? BigDecimal.ZERO : v;
    }
}
