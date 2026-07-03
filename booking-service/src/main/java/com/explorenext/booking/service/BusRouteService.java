package com.explorenext.booking.service;

import com.explorenext.booking.dto.request.BusRouteUpsertRequest;
import com.explorenext.booking.dto.response.BusRouteResponse;
import com.explorenext.booking.entity.BusRoute;
import com.explorenext.booking.entity.Partner;
import com.explorenext.booking.exception.BookingException;
import com.explorenext.booking.repository.BusRouteRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class BusRouteService {
    private final BusRouteRepository routeRepository;
    private final BusOperatorService operatorService;
    private final BusMapper mapper;
    private final BusSeatLayoutHelper jsonHelper;

    public List<BusRouteResponse> listForOperator(Partner partner, UUID operatorId) {
        operatorService.requireOwned(partner, operatorId);
        return routeRepository.findByOperator_IdAndDeletedFalseOrderByCreatedAtDesc(operatorId)
                .stream().map(mapper::toRoute).collect(Collectors.toList());
    }

    @Transactional
    public BusRouteResponse create(Partner partner, UUID operatorId, BusRouteUpsertRequest req) {
        var op = operatorService.requireOwned(partner, operatorId);
        BusRoute route = BusRoute.builder().operator(op).build();
        apply(route, req);
        return mapper.toRoute(routeRepository.save(route));
    }

    @Transactional
    public BusRouteResponse update(Partner partner, UUID operatorId, UUID routeId, BusRouteUpsertRequest req) {
        BusRoute route = requireRoute(partner, operatorId, routeId);
        apply(route, req);
        return mapper.toRoute(routeRepository.save(route));
    }

    @Transactional
    public void delete(Partner partner, UUID operatorId, UUID routeId) {
        BusRoute route = requireRoute(partner, operatorId, routeId);
        route.setDeleted(true);
        route.setDeletedAt(Instant.now());
        routeRepository.save(route);
    }

    public BusRoute requireRoute(Partner partner, UUID operatorId, UUID routeId) {
        operatorService.requireOwned(partner, operatorId);
        return routeRepository.findByIdAndOperator_IdAndDeletedFalse(routeId, operatorId)
                .orElseThrow(() -> new BookingException("Route not found", HttpStatus.NOT_FOUND));
    }

    public BusRoute requireActiveRoute(UUID routeId) {
        BusRoute route = routeRepository.findById(routeId)
                .filter(r -> !r.isDeleted())
                .orElseThrow(() -> new BookingException("Route not found", HttpStatus.NOT_FOUND));
        if (!route.isActive()) throw new BookingException("Route is inactive", HttpStatus.BAD_REQUEST);
        return route;
    }

    private void apply(BusRoute route, BusRouteUpsertRequest req) {
        route.setName(req.getName());
        route.setOrigin(req.getOrigin());
        route.setDestination(req.getDestination());
        route.setOriginLat(req.getOriginLat());
        route.setOriginLng(req.getOriginLng());
        route.setDestinationLat(req.getDestinationLat());
        route.setDestinationLng(req.getDestinationLng());
        route.setIntermediateStops(jsonHelper.stopsToJson(req.getIntermediateStops()));
        if (req.getDistanceKm() != null) route.setDistanceKm(req.getDistanceKm());
        if (req.getDurationMinutes() > 0) route.setDurationMinutes(req.getDurationMinutes());
        if (req.getFrequency() != null) route.setFrequency(req.getFrequency());
        if (req.getActive() != null) route.setActive(req.getActive());
    }
}
