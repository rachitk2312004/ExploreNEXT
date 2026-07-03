package com.explorenext.booking.service;

import com.explorenext.booking.dto.request.BusUpsertRequest;
import com.explorenext.booking.dto.response.BusResponse;
import com.explorenext.booking.entity.Bus;
import com.explorenext.booking.entity.Partner;
import com.explorenext.booking.entity.PropertyImage;
import com.explorenext.booking.enums.BusFleetStatus;
import com.explorenext.booking.enums.SeatLayoutType;
import com.explorenext.booking.exception.BookingException;
import com.explorenext.booking.repository.BusRepository;
import com.explorenext.booking.repository.PropertyImageRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class BusFleetService {
    private final BusRepository busRepository;
    private final BusOperatorService operatorService;
    private final PropertyImageRepository imageRepository;
    private final BusMapper mapper;
    private final BusSeatLayoutHelper seatLayoutHelper;
    private final HotelMapper hotelMapper;

    public List<BusResponse> listForOperator(Partner partner, UUID operatorId) {
        operatorService.requireOwned(partner, operatorId);
        return busRepository.findByOperator_IdAndDeletedFalseOrderByCreatedAtDesc(operatorId)
                .stream().map(b -> toResponse(b, Set.of())).collect(Collectors.toList());
    }

    public BusResponse get(Partner partner, UUID operatorId, UUID busId) {
        return toResponse(requireBus(partner, operatorId, busId), Set.of());
    }

    @Transactional
    public BusResponse create(Partner partner, UUID operatorId, BusUpsertRequest req) {
        var op = operatorService.requireOwned(partner, operatorId);
        Bus bus = Bus.builder().operator(op).build();
        apply(bus, req);
        return toResponse(busRepository.save(bus), Set.of());
    }

    @Transactional
    public BusResponse update(Partner partner, UUID operatorId, UUID busId, BusUpsertRequest req) {
        Bus bus = requireBus(partner, operatorId, busId);
        apply(bus, req);
        return toResponse(busRepository.save(bus), Set.of());
    }

    @Transactional
    public void delete(Partner partner, UUID operatorId, UUID busId) {
        Bus bus = requireBus(partner, operatorId, busId);
        bus.setDeleted(true);
        bus.setDeletedAt(Instant.now());
        busRepository.save(bus);
    }

    public Bus requireBus(Partner partner, UUID operatorId, UUID busId) {
        operatorService.requireOwned(partner, operatorId);
        return busRepository.findByIdAndOperator_IdAndDeletedFalse(busId, operatorId)
                .orElseThrow(() -> new BookingException("Bus not found", HttpStatus.NOT_FOUND));
    }

    public Bus requireActiveBus(UUID busId) {
        Bus bus = busRepository.findById(busId)
                .filter(b -> !b.isDeleted())
                .orElseThrow(() -> new BookingException("Bus not found", HttpStatus.NOT_FOUND));
        if (bus.getStatus() != BusFleetStatus.ACTIVE || !bus.isVisible()) {
            throw new BookingException("Bus is not available", HttpStatus.CONFLICT);
        }
        return bus;
    }

    private BusResponse toResponse(Bus bus, Set<String> booked) {
        List<PropertyImage> images = imageRepository.findByOwnerTypeAndOwnerIdAndDeletedFalseOrderBySortOrderAsc(
                PropertyImageService.OWNER_BUS, bus.getId());
        return mapper.toBus(bus, images, booked);
    }

    private void apply(Bus bus, BusUpsertRequest req) {
        bus.setName(req.getName());
        bus.setRegistrationNumber(req.getRegistrationNumber());
        if (req.getBusType() != null) bus.setBusType(req.getBusType());
        if (req.getCapacity() > 0) bus.setCapacity(req.getCapacity());
        bus.setAmenities(hotelMapper.listToCsv(req.getAmenities()));
        if (req.getLayoutType() != null) bus.setLayoutType(req.getLayoutType());
        var seats = req.getSeats();
        if (seats == null || seats.isEmpty()) {
            seats = seatLayoutHelper.defaultLayout(bus.getCapacity(),
                    bus.getLayoutType() == null ? SeatLayoutType.TWO_BY_TWO.name() : bus.getLayoutType().name());
        }
        bus.setSeatLayoutJson(seatLayoutHelper.toJson(seats));
        if (req.getStatus() != null) bus.setStatus(req.getStatus());
        if (req.getVisible() != null) bus.setVisible(req.getVisible());
        bus.setCoverImageUrl(req.getCoverImageUrl());
    }
}
