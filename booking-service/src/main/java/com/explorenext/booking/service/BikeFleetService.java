package com.explorenext.booking.service;

import com.explorenext.booking.dto.request.BikeUpsertRequest;
import com.explorenext.booking.dto.response.BikeResponse;
import com.explorenext.booking.entity.*;
import com.explorenext.booking.enums.BikeFleetStatus;
import com.explorenext.booking.exception.BookingException;
import com.explorenext.booking.repository.BikeRepository;
import com.explorenext.booking.repository.PropertyImageRepository;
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
public class BikeFleetService {
    private final BikeRepository bikeRepository;
    private final BikeOperatorService operatorService;
    private final PropertyImageRepository imageRepository;
    private final BikeMapper mapper;

    public List<BikeResponse> listForOperator(Partner partner, UUID operatorId) {
        operatorService.requireOwned(partner, operatorId);
        return bikeRepository.findByOperator_IdAndDeletedFalseOrderByCreatedAtDesc(operatorId)
                .stream().map(this::toResponse).collect(Collectors.toList());
    }

    @Transactional
    public BikeResponse create(Partner partner, UUID operatorId, BikeUpsertRequest req) {
        var op = operatorService.requireOwned(partner, operatorId);
        Bike bike = Bike.builder().operator(op).build();
        apply(bike, req);
        return toResponse(bikeRepository.save(bike));
    }

    @Transactional
    public BikeResponse update(Partner partner, UUID operatorId, UUID bikeId, BikeUpsertRequest req) {
        Bike bike = requireBike(partner, operatorId, bikeId);
        apply(bike, req);
        return toResponse(bikeRepository.save(bike));
    }

    @Transactional
    public void delete(Partner partner, UUID operatorId, UUID bikeId) {
        Bike bike = requireBike(partner, operatorId, bikeId);
        bike.setDeleted(true);
        bike.setDeletedAt(Instant.now());
        bikeRepository.save(bike);
    }

    public Bike requireBike(Partner partner, UUID operatorId, UUID bikeId) {
        operatorService.requireOwned(partner, operatorId);
        return bikeRepository.findByIdAndOperator_IdAndDeletedFalse(bikeId, operatorId)
                .orElseThrow(() -> new BookingException("Bike not found", HttpStatus.NOT_FOUND));
    }

    public Bike requireRentableBike(UUID bikeId) {
        Bike bike = bikeRepository.findById(bikeId).filter(b -> !b.isDeleted())
                .orElseThrow(() -> new BookingException("Bike not found", HttpStatus.NOT_FOUND));
        if (bike.getStatus() != BikeFleetStatus.ACTIVE || !bike.isVisible())
            throw new BookingException("Bike is not available for rental", HttpStatus.CONFLICT);
        if (bike.getMaintenanceUntil() != null && bike.getMaintenanceUntil().isAfter(Instant.now()))
            throw new BookingException("Bike is under maintenance", HttpStatus.CONFLICT);
        return bike;
    }

    private BikeResponse toResponse(Bike bike) {
        var images = imageRepository.findByOwnerTypeAndOwnerIdAndDeletedFalseOrderBySortOrderAsc(
                PropertyImageService.OWNER_BIKE, bike.getId());
        return mapper.toBike(bike, images);
    }

    private void apply(Bike b, BikeUpsertRequest req) {
        b.setName(req.getName());
        b.setBrand(req.getBrand());
        b.setModel(req.getModel());
        b.setYear(req.getYear());
        b.setRegistrationNumber(req.getRegistrationNumber());
        if (req.getCategory() != null) b.setCategory(req.getCategory());
        b.setEngineCc(req.getEngineCc());
        b.setFuelType(req.getFuelType());
        b.setTransmission(req.getTransmission());
        if (req.getHelmetIncluded() != null) b.setHelmetIncluded(req.getHelmetIncluded());
        if (req.getTopBox() != null) b.setTopBox(req.getTopBox());
        if (req.getMobileHolder() != null) b.setMobileHolder(req.getMobileHolder());
        if (req.getAbs() != null) b.setAbs(req.getAbs());
        b.setMileage(req.getMileage());
        b.setColor(req.getColor());
        b.setHourlyRate(req.getHourlyRate());
        b.setHalfDayRate(req.getHalfDayRate());
        b.setFullDayRate(req.getFullDayRate());
        b.setWeeklyRate(req.getWeeklyRate());
        b.setMonthlyRate(req.getMonthlyRate());
        if (req.getStatus() != null) b.setStatus(req.getStatus());
        if (req.getVisible() != null) b.setVisible(req.getVisible());
        b.setMaintenanceUntil(req.getMaintenanceUntil());
        b.setCoverImageUrl(req.getCoverImageUrl());
    }
}
