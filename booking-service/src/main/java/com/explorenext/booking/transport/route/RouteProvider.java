package com.explorenext.booking.transport.route;

/**
 * Integration boundary for distance/ETA estimation. The platform does NOT hardcode
 * any maps provider: a default great-circle implementation ships out of the box, and
 * a Google/Mapbox/OSRM-backed bean can replace it simply by declaring a {@link RouteProvider}
 * with higher precedence. Reused by all transport verticals.
 */
public interface RouteProvider {

    /** A stable identifier for the provider (e.g. "haversine", "google"). */
    String name();

    /**
     * Estimate the driving distance and duration between two coordinates.
     * Implementations should be side-effect free and fast.
     */
    RouteEstimate estimate(double fromLat, double fromLng, double toLat, double toLng);
}
