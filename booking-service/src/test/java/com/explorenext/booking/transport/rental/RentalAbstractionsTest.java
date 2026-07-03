package com.explorenext.booking.transport.rental;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class RentalAbstractionsTest {

  private final RentalAvailability availability = new RentalAvailability();
  private final RentalFareBuilder fareBuilder = new RentalFareBuilder();
  private final RentalCalendar calendar = new RentalCalendar();

  @Test
  void rentalPeriod_rejectsInvalidWindow() {
    Instant now = Instant.now();
    assertThrows(IllegalArgumentException.class, () -> new RentalPeriod(now, now));
    assertThrows(IllegalArgumentException.class, () -> new RentalPeriod(now.plus(2, ChronoUnit.HOURS), now));
  }

  @Test
  void availability_detectsOverlapAndMaintenance() {
    Instant pickup = Instant.parse("2026-07-10T10:00:00Z");
    Instant ret = Instant.parse("2026-07-10T18:00:00Z");
    RentalPeriod requested = new RentalPeriod(pickup, ret);

    var existing = List.of(new RentalAvailability.BookingWindow(
        UUID.randomUUID(), Instant.parse("2026-07-10T12:00:00Z"), Instant.parse("2026-07-10T20:00:00Z")));

    assertTrue(availability.hasConflict(requested, existing, null));
    assertFalse(availability.hasConflict(requested, existing, existing.get(0).bookingId()));
    assertTrue(availability.isUnderMaintenance(pickup, ret, Instant.parse("2026-07-11T00:00:00Z")));
    assertFalse(availability.isUnderMaintenance(pickup, ret, Instant.parse("2026-07-09T00:00:00Z")));
  }

  @Test
  void fareBuilder_computesRentalFareWithDepositAndWeekend() {
    RentalFareBuilder.RentalRateCard rates = RentalFareBuilder.RentalRateCard.builder()
        .currency("INR")
        .hourlyRate(BigDecimal.valueOf(100))
        .fullDayRate(BigDecimal.valueOf(800))
        .weekendSurchargePercent(BigDecimal.TEN)
        .seasonalMultiplier(BigDecimal.ONE)
        .platformFeePercent(BigDecimal.valueOf(5))
        .gstPercent(BigDecimal.valueOf(18))
        .depositFlat(BigDecimal.valueOf(500))
        .depositPercent(BigDecimal.ZERO)
        .lateFeePerHour(BigDecimal.valueOf(50))
        .build();

    RentalPeriod period = new RentalPeriod(
        Instant.parse("2026-07-11T10:00:00Z"),
        Instant.parse("2026-07-12T10:00:00Z"));

    var input = new RentalFareBuilder.RentalFareInput(
        RentalType.FULL_DAY, period, rates, true, BigDecimal.ZERO, null, 0, BigDecimal.TEN);
    RentalFareBuilder.RentalFareResult result = fareBuilder.build(input);

    assertEquals(BigDecimal.valueOf(800), result.baseRental());
    assertTrue(result.weekendSurcharge().signum() > 0);
    assertEquals(BigDecimal.valueOf(500), result.deposit().getComputedAmount());
    assertTrue(result.fareQuote().getBaseFare().compareTo(result.baseRental()) > 0);
  }

  @Test
  void fareBuilder_lateFeeAppliesMinimumOneHour() {
    Instant scheduled = Instant.parse("2026-07-10T18:00:00Z");
    Instant actual = scheduled.plus(30, ChronoUnit.MINUTES);
    LateFee fee = fareBuilder.computeLateFee(scheduled, actual, BigDecimal.valueOf(100));
    assertEquals(1, fee.getLateHours());
    assertEquals(BigDecimal.valueOf(100).setScale(2), fee.getTotal());
  }

  @Test
  void calendar_detectsWeekendInPeriod() {
    RentalPeriod weekend = new RentalPeriod(
        Instant.parse("2026-07-11T10:00:00Z"),
        Instant.parse("2026-07-12T10:00:00Z"));
    assertTrue(calendar.periodTouchesWeekend(weekend, java.time.ZoneId.of("UTC")));
  }

  @Test
  void fareBuilder_appliesAirportAndInsuranceSurcharges() {
    RentalFareBuilder.RentalRateCard rates = RentalFareBuilder.RentalRateCard.builder()
        .currency("INR").fullDayRate(BigDecimal.valueOf(2000))
        .weekendSurchargePercent(BigDecimal.ZERO).seasonalMultiplier(BigDecimal.ONE)
        .platformFeePercent(BigDecimal.ZERO).gstPercent(BigDecimal.ZERO)
        .depositFlat(BigDecimal.ZERO).depositPercent(BigDecimal.ZERO)
        .lateFeePerHour(BigDecimal.ZERO).build();
    RentalPeriod period = new RentalPeriod(
        Instant.parse("2026-07-10T10:00:00Z"), Instant.parse("2026-07-11T10:00:00Z"));
    RentalSurcharges surcharges = RentalSurcharges.builder()
        .airportPickup(BigDecimal.valueOf(500))
        .airportReturn(BigDecimal.valueOf(300))
        .insurance(BigDecimal.valueOf(200))
        .build();
    var input = new RentalFareBuilder.RentalFareInput(
        RentalType.FULL_DAY, period, rates, false, BigDecimal.ZERO, null, 0, BigDecimal.ZERO, surcharges);
    var result = fareBuilder.build(input);
    assertEquals(BigDecimal.valueOf(3000), result.fareQuote().getBaseFare());
    assertEquals(BigDecimal.valueOf(500), result.surcharges().airportPickup());
  }
}
