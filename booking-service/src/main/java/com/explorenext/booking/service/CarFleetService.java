package com.explorenext.booking.service;

import com.explorenext.booking.dto.request.CarUpsertRequest;
import com.explorenext.booking.dto.response.CarResponse;
import com.explorenext.booking.entity.*;
import com.explorenext.booking.enums.CarFleetStatus;
import com.explorenext.booking.exception.BookingException;
import com.explorenext.booking.repository.CarRepository;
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
public class CarFleetService {
    private final CarRepository carRepository;
    private final CarOperatorService operatorService;
    private final PropertyImageRepository imageRepository;
    private final CarMapper mapper;

    public List<CarResponse> listForOperator(Partner partner, UUID operatorId) {
        operatorService.requireOwned(partner, operatorId);
        return carRepository.findByOperator_IdAndDeletedFalseOrderByCreatedAtDesc(operatorId)
                .stream().map(this::toResponse).collect(Collectors.toList());
    }

    @Transactional
    public CarResponse create(Partner partner, UUID operatorId, CarUpsertRequest req) {
        var op = operatorService.requireOwned(partner, operatorId);
        Car car = Car.builder().operator(op).build();
        apply(car, req);
        return toResponse(carRepository.save(car));
    }

    @Transactional
    public CarResponse update(Partner partner, UUID operatorId, UUID carId, CarUpsertRequest req) {
        Car car = requireCar(partner, operatorId, carId);
        apply(car, req);
        return toResponse(carRepository.save(car));
    }

    @Transactional
    public void delete(Partner partner, UUID operatorId, UUID carId) {
        Car car = requireCar(partner, operatorId, carId);
        car.setDeleted(true);
        car.setDeletedAt(Instant.now());
        carRepository.save(car);
    }

    public Car requireCar(Partner partner, UUID operatorId, UUID carId) {
        operatorService.requireOwned(partner, operatorId);
        return carRepository.findByIdAndOperator_IdAndDeletedFalse(carId, operatorId)
                .orElseThrow(() -> new BookingException("Car not found", HttpStatus.NOT_FOUND));
    }

    public Car requireRentableCar(UUID carId) {
        Car car = carRepository.findById(carId).filter(c -> !c.isDeleted())
                .orElseThrow(() -> new BookingException("Car not found", HttpStatus.NOT_FOUND));
        if (car.getStatus() != CarFleetStatus.ACTIVE || !car.isVisible())
            throw new BookingException("Car is not available for rental", HttpStatus.CONFLICT);
        if (car.getMaintenanceUntil() != null && car.getMaintenanceUntil().isAfter(Instant.now()))
            throw new BookingException("Car is under maintenance", HttpStatus.CONFLICT);
        return car;
    }

    private CarResponse toResponse(Car car) {
        var images = imageRepository.findByOwnerTypeAndOwnerIdAndDeletedFalseOrderBySortOrderAsc(
                PropertyImageService.OWNER_CAR, car.getId());
        return mapper.toCar(car, images);
    }

    private void apply(Car c, CarUpsertRequest req) {
        c.setName(req.getName());
        c.setBrand(req.getBrand());
        c.setModel(req.getModel());
        c.setYear(req.getYear());
        c.setRegistrationNumber(req.getRegistrationNumber());
        if (req.getCategory() != null) c.setCategory(req.getCategory());
        c.setFuelType(req.getFuelType());
        c.setTransmission(req.getTransmission());
        if (req.getSeats() != null) c.setSeats(req.getSeats());
        if (req.getDoors() != null) c.setDoors(req.getDoors());
        c.setLuggageCapacity(req.getLuggageCapacity());
        if (req.getAirConditioning() != null) c.setAirConditioning(req.getAirConditioning());
        if (req.getGps() != null) c.setGps(req.getGps());
        if (req.getBluetooth() != null) c.setBluetooth(req.getBluetooth());
        if (req.getChildSeat() != null) c.setChildSeat(req.getChildSeat());
        c.setColor(req.getColor());
        c.setHourlyRate(req.getHourlyRate());
        c.setDailyRate(req.getDailyRate());
        c.setWeeklyRate(req.getWeeklyRate());
        c.setMonthlyRate(req.getMonthlyRate());
        if (req.getStatus() != null) c.setStatus(req.getStatus());
        if (req.getVisible() != null) c.setVisible(req.getVisible());
        c.setMaintenanceUntil(req.getMaintenanceUntil());
        c.setCoverImageUrl(req.getCoverImageUrl());
    }
}
