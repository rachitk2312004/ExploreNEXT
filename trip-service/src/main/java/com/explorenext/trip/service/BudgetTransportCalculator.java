package com.explorenext.trip.service;

import com.explorenext.trip.config.AppProperties;
import com.explorenext.trip.entity.Trip;
import com.explorenext.trip.entity.TripTransport;
import com.explorenext.trip.enums.TransportType;

import java.math.BigDecimal;
import java.math.RoundingMode;

public final class BudgetTransportCalculator {

    private BudgetTransportCalculator() {
    }

    public record TransportPlan(
            BigDecimal totalCost,
            BigDecimal perPerson,
            int vehicleSeats,
            String vehicleLabel,
            BigDecimal petrolCost,
            BigDecimal rentalCost,
            BigDecimal tollCost,
            BigDecimal parkingCost) {
    }

    public static TransportPlan compute(Trip trip, int travelers, AppProperties props) {
        int seats = travelers <= 4 ? 4 : (travelers <= 6 ? 6 : 8);
        TripTransport t = trip.getTransport();
        TransportType type = t != null ? t.getTransportType() : null;

        BigDecimal petrol = BigDecimal.ZERO;
        BigDecimal rental = BigDecimal.ZERO;
        BigDecimal toll = BigDecimal.ZERO;
        BigDecimal parking = BigDecimal.ZERO;
        BigDecimal total;

        if (t != null) {
            toll = nullToZero(t.getTollEstimate());
            parking = nullToZero(t.getParkingEstimate());
        }

        if (type == TransportType.PERSONAL_VEHICLE && trip.getTotalDistanceKm() != null) {
            BigDecimal km = capSightseeingKm(trip.getTotalDistanceKm());
            BigDecimal perKm = t != null && t.getFuelCostPerKm() != null
                    ? t.getFuelCostPerKm()
                    : props.getBudget().getFuelCostPerKm();
            petrol = km.multiply(perKm).setScale(2, RoundingMode.HALF_UP);
            total = petrol.add(toll).add(parking);
        } else if (t != null && t.getEstimatedCost() != null) {
            total = t.getEstimatedCost();
            if (type == TransportType.CAR_RENTAL || type == TransportType.BIKE_RENTAL || type == TransportType.TAXI) {
                rental = total;
            }
        } else if (trip.getTotalDistanceKm() != null) {
            total = capSightseeingKm(trip.getTotalDistanceKm())
                    .multiply(props.getBudget().getLocalTransportPerKm())
                    .setScale(2, RoundingMode.HALF_UP);
        } else {
            total = BigDecimal.ZERO;
        }

        int paying = Math.max(1, travelers);
        BigDecimal perPerson = total.divide(BigDecimal.valueOf(paying), 2, RoundingMode.HALF_UP);
        String label = switch (type != null ? type : TransportType.TAXI) {
            case CAR_RENTAL -> seats + "-seater cab / car rental (split " + paying + " ways)";
            case TAXI -> seats + "-seater taxi (split " + paying + " ways)";
            case BUS, TRAIN, FLIGHT -> type.name().toLowerCase() + " (per booking)";
            case BIKE_RENTAL -> "bike rental";
            case PERSONAL_VEHICLE -> "self-drive fuel";
            default -> seats + "-seater vehicle";
        };

        return new TransportPlan(total, perPerson, seats, label, petrol, rental, toll, parking);
    }

    /** Cap unrealistic cumulative route distance from itinerary legs. */
    static BigDecimal capSightseeingKm(BigDecimal km) {
        if (km == null) {
            return BigDecimal.ZERO;
        }
        BigDecimal cap = new BigDecimal("350");
        return km.compareTo(cap) > 0 ? cap : km;
    }

    private static BigDecimal nullToZero(BigDecimal v) {
        return v != null ? v : BigDecimal.ZERO;
    }
}
