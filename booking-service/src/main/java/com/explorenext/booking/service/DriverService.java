package com.explorenext.booking.service;

import com.explorenext.booking.dto.request.DriverUpsertRequest;
import com.explorenext.booking.dto.response.DriverResponse;
import com.explorenext.booking.entity.Driver;
import com.explorenext.booking.entity.Partner;
import com.explorenext.booking.entity.TaxiOperator;
import com.explorenext.booking.entity.Vehicle;
import com.explorenext.booking.enums.DriverVerificationStatus;
import com.explorenext.booking.exception.BookingException;
import com.explorenext.booking.repository.DriverRepository;
import com.explorenext.booking.repository.VehicleRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

/** Driver CRUD, vehicle assignment, and availability — scoped to an owner-verified operator. */
@Service
@RequiredArgsConstructor
public class DriverService {
    private final DriverRepository driverRepository;
    private final VehicleRepository vehicleRepository;
    private final TaxiOperatorService operatorService;
    private final TaxiMapper mapper;

    public List<DriverResponse> listForOperator(Partner partner, UUID operatorId) {
        operatorService.requireOwned(partner, operatorId);
        return driverRepository.findByOperator_IdAndDeletedFalseOrderByCreatedAtDesc(operatorId)
                .stream().map(this::buildResponse).collect(Collectors.toList());
    }

    public DriverResponse get(Partner partner, UUID operatorId, UUID driverId) {
        return buildResponse(requireOwned(partner, operatorId, driverId));
    }

    @Transactional
    public DriverResponse create(Partner partner, UUID operatorId, DriverUpsertRequest req) {
        TaxiOperator operator = operatorService.requireOwned(partner, operatorId);
        Driver driver = Driver.builder().operator(operator).build();
        apply(driver, operatorId, req);
        return buildResponse(driverRepository.save(driver));
    }

    @Transactional
    public DriverResponse update(Partner partner, UUID operatorId, UUID driverId, DriverUpsertRequest req) {
        Driver driver = requireOwned(partner, operatorId, driverId);
        apply(driver, operatorId, req);
        return buildResponse(driverRepository.save(driver));
    }

    @Transactional
    public DriverResponse setAvailability(Partner partner, UUID operatorId, UUID driverId, boolean available) {
        Driver driver = requireOwned(partner, operatorId, driverId);
        driver.setAvailable(available);
        return buildResponse(driverRepository.save(driver));
    }

    @Transactional
    public void delete(Partner partner, UUID operatorId, UUID driverId) {
        Driver driver = requireOwned(partner, operatorId, driverId);
        driver.setDeleted(true);
        driver.setDeletedAt(Instant.now());
        driverRepository.save(driver);
    }

    public Driver requireOwned(Partner partner, UUID operatorId, UUID driverId) {
        operatorService.requireOwned(partner, operatorId);
        Driver driver = driverRepository.findByIdAndDeletedFalse(driverId)
                .orElseThrow(() -> new BookingException("Driver not found", HttpStatus.NOT_FOUND));
        if (!driver.getOperator().getId().equals(operatorId)) {
            throw new BookingException("Driver does not belong to this operator", HttpStatus.FORBIDDEN);
        }
        return driver;
    }

    public DriverResponse buildResponse(Driver driver) {
        String vehicleName = null;
        if (driver.getAssignedVehicleId() != null) {
            vehicleName = vehicleRepository.findByIdAndDeletedFalse(driver.getAssignedVehicleId())
                    .map(Vehicle::getName).orElse(null);
        }
        return mapper.toDriver(driver, vehicleName);
    }

    private void apply(Driver d, UUID operatorId, DriverUpsertRequest req) {
        d.setName(req.getName());
        d.setLicenseNumber(req.getLicenseNumber().trim().toUpperCase());
        d.setPhone(req.getPhone());
        d.setLanguages(toCsv(req.getLanguages()));
        d.setExperienceYears(req.getExperienceYears());
        d.setRating(req.getRating());
        if (req.getAssignedVehicleId() != null) {
            Vehicle vehicle = vehicleRepository.findByIdAndDeletedFalse(req.getAssignedVehicleId())
                    .orElseThrow(() -> new BookingException("Assigned vehicle not found", HttpStatus.BAD_REQUEST));
            if (!vehicle.getOperator().getId().equals(operatorId)) {
                throw new BookingException("Assigned vehicle belongs to another operator", HttpStatus.BAD_REQUEST);
            }
        }
        d.setAssignedVehicleId(req.getAssignedVehicleId());
        d.setVerificationStatus(req.getVerificationStatus() == null
                ? DriverVerificationStatus.PENDING : req.getVerificationStatus());
        d.setAvailable(req.isAvailable());
        d.setActive(req.isActive());
        d.setPhotoUrl(req.getPhotoUrl());
    }

    private String toCsv(List<String> values) {
        if (values == null || values.isEmpty()) {
            return null;
        }
        return values.stream().filter(v -> v != null && !v.isBlank()).map(String::trim)
                .distinct().collect(Collectors.joining(","));
    }
}
