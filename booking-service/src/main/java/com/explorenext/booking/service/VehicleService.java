package com.explorenext.booking.service;

import com.explorenext.booking.dto.request.VehicleUpsertRequest;
import com.explorenext.booking.dto.response.VehicleResponse;
import com.explorenext.booking.entity.Partner;
import com.explorenext.booking.entity.PropertyImage;
import com.explorenext.booking.entity.TaxiOperator;
import com.explorenext.booking.entity.Vehicle;
import com.explorenext.booking.enums.VehicleStatus;
import com.explorenext.booking.exception.BookingException;
import com.explorenext.booking.repository.PropertyImageRepository;
import com.explorenext.booking.repository.VehicleRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

/** Fleet vehicle CRUD scoped to an owner-verified operator. */
@Service
@RequiredArgsConstructor
public class VehicleService {
    private final VehicleRepository vehicleRepository;
    private final PropertyImageRepository imageRepository;
    private final TaxiOperatorService operatorService;
    private final TaxiMapper mapper;

    public List<VehicleResponse> listForOperator(Partner partner, UUID operatorId) {
        operatorService.requireOwned(partner, operatorId);
        return vehicleRepository.findByOperator_IdAndDeletedFalseOrderByCreatedAtDesc(operatorId)
                .stream().map(this::buildResponse).collect(Collectors.toList());
    }

    public VehicleResponse get(Partner partner, UUID operatorId, UUID vehicleId) {
        return buildResponse(requireOwned(partner, operatorId, vehicleId));
    }

    @Transactional
    public VehicleResponse create(Partner partner, UUID operatorId, VehicleUpsertRequest req) {
        TaxiOperator operator = operatorService.requireOwned(partner, operatorId);
        Vehicle vehicle = Vehicle.builder().operator(operator).build();
        apply(vehicle, req);
        return buildResponse(vehicleRepository.save(vehicle));
    }

    @Transactional
    public VehicleResponse update(Partner partner, UUID operatorId, UUID vehicleId, VehicleUpsertRequest req) {
        Vehicle vehicle = requireOwned(partner, operatorId, vehicleId);
        apply(vehicle, req);
        return buildResponse(vehicleRepository.save(vehicle));
    }

    @Transactional
    public void delete(Partner partner, UUID operatorId, UUID vehicleId) {
        Vehicle vehicle = requireOwned(partner, operatorId, vehicleId);
        vehicle.setDeleted(true);
        vehicle.setDeletedAt(Instant.now());
        vehicleRepository.save(vehicle);
    }

    public Vehicle requireOwned(Partner partner, UUID operatorId, UUID vehicleId) {
        operatorService.requireOwned(partner, operatorId);
        Vehicle vehicle = vehicleRepository.findByIdAndDeletedFalse(vehicleId)
                .orElseThrow(() -> new BookingException("Vehicle not found", HttpStatus.NOT_FOUND));
        if (!vehicle.getOperator().getId().equals(operatorId)) {
            throw new BookingException("Vehicle does not belong to this operator", HttpStatus.FORBIDDEN);
        }
        return vehicle;
    }

    public VehicleResponse buildResponse(Vehicle vehicle) {
        List<PropertyImage> images = imageRepository
                .findByOwnerTypeAndOwnerIdAndDeletedFalseOrderBySortOrderAsc(PropertyImageService.OWNER_TAXI_VEHICLE, vehicle.getId());
        return mapper.toVehicle(vehicle, images);
    }

    private void apply(Vehicle v, VehicleUpsertRequest req) {
        v.setName(req.getName());
        v.setRegistrationNumber(req.getRegistrationNumber().trim().toUpperCase());
        v.setCategory(req.getCategory());
        v.setFuelType(req.getFuelType());
        v.setTransmission(req.getTransmission());
        v.setSeats(req.getSeats());
        v.setLuggageCapacity(req.getLuggageCapacity());
        v.setAirConditioning(req.isAirConditioning());
        v.setColor(req.getColor());
        v.setBaseFare(nz(req.getBaseFare()));
        v.setPerKmRate(nz(req.getPerKmRate()));
        v.setPerMinuteRate(nz(req.getPerMinuteRate()));
        v.setStatus(req.getStatus() == null ? VehicleStatus.ACTIVE : req.getStatus());
        v.setVisible(req.isVisible());
        v.setCoverImageUrl(req.getCoverImageUrl());
    }

    private BigDecimal nz(BigDecimal v) {
        return v == null ? BigDecimal.ZERO : v;
    }
}
