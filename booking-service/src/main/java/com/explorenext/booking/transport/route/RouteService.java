package com.explorenext.booking.transport.route;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * Thin facade over the active {@link RouteProvider}. Verticals depend on this service
 * rather than a concrete provider, so swapping the maps backend never touches business code.
 */
@Service
@RequiredArgsConstructor
public class RouteService {
    private final RouteProvider provider;

    public RouteEstimate estimate(double fromLat, double fromLng, double toLat, double toLng) {
        return provider.estimate(fromLat, fromLng, toLat, toLng);
    }

    public String providerName() {
        return provider.name();
    }
}
