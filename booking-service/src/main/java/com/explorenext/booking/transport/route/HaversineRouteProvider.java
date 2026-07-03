package com.explorenext.booking.transport.route;

import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * Default {@link RouteProvider}: great-circle (haversine) distance plus a city-traffic
 * road factor and average urban speed for the ETA. This keeps the provider boundary clean
 * and overridable — a maps-backed RouteProvider can replace it simply by being annotated
 * {@code @Primary}.
 */
@Component
public class HaversineRouteProvider implements RouteProvider {

    /** Real roads are longer than the straight line; this approximates the detour. */
    private static final double ROAD_FACTOR = 1.30;
    /** Average effective speed (km/h) used to derive the ETA. */
    private static final double AVG_SPEED_KMH = 30.0;
    private static final double EARTH_RADIUS_KM = 6371.0;

    @Override
    public String name() {
        return "haversine";
    }

    @Override
    public RouteEstimate estimate(double fromLat, double fromLng, double toLat, double toLng) {
        double dLat = Math.toRadians(toLat - fromLat);
        double dLng = Math.toRadians(toLng - fromLng);
        double a = Math.sin(dLat / 2) * Math.sin(dLat / 2)
                + Math.cos(Math.toRadians(fromLat)) * Math.cos(Math.toRadians(toLat))
                * Math.sin(dLng / 2) * Math.sin(dLng / 2);
        double straightKm = EARTH_RADIUS_KM * 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
        double roadKm = straightKm * ROAD_FACTOR;
        int minutes = (int) Math.max(1, Math.round(roadKm / AVG_SPEED_KMH * 60.0));
        BigDecimal distance = BigDecimal.valueOf(roadKm).setScale(2, RoundingMode.HALF_UP);
        return new RouteEstimate(distance, minutes, name());
    }
}
