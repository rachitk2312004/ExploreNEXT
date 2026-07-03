package com.explorenext.booking.service;

import com.explorenext.booking.dto.request.HotelRoomUpsertRequest;
import com.explorenext.booking.dto.response.HotelRoomResponse;
import com.explorenext.booking.entity.Hotel;
import com.explorenext.booking.entity.HotelRoom;
import com.explorenext.booking.entity.Partner;
import com.explorenext.booking.entity.PropertyImage;
import com.explorenext.booking.exception.BookingException;
import com.explorenext.booking.repository.HotelRoomRepository;
import com.explorenext.booking.repository.PropertyImageRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

/** Room-type CRUD plus duplicate / archive / restore / soft-delete. */
@Service
@RequiredArgsConstructor
public class HotelRoomService {
    private final HotelRoomRepository roomRepository;
    private final PropertyImageRepository imageRepository;
    private final HotelService hotelService;
    private final AmenityService amenityService;
    private final HotelMapper mapper;

    public List<HotelRoomResponse> list(Partner partner, UUID hotelId) {
        hotelService.requireOwned(partner, hotelId);
        return roomRepository.findByHotel_IdAndDeletedFalseOrderByCreatedAtAsc(hotelId)
                .stream().map(this::withImages).collect(Collectors.toList());
    }

    @Transactional
    public HotelRoomResponse create(Partner partner, UUID hotelId, HotelRoomUpsertRequest req) {
        Hotel hotel = hotelService.requireOwned(partner, hotelId);
        amenityService.requireValid(req.getAmenities());
        HotelRoom room = HotelRoom.builder().hotel(hotel).build();
        apply(room, req);
        return withImages(roomRepository.save(room));
    }

    @Transactional
    public HotelRoomResponse update(Partner partner, UUID roomId, HotelRoomUpsertRequest req) {
        amenityService.requireValid(req.getAmenities());
        HotelRoom room = requireOwnedRoom(partner, roomId);
        apply(room, req);
        return withImages(roomRepository.save(room));
    }

    @Transactional
    public void delete(Partner partner, UUID roomId) {
        HotelRoom room = requireOwnedRoom(partner, roomId);
        room.setDeleted(true);
        room.setDeletedAt(Instant.now());
        roomRepository.save(room);
    }

    @Transactional
    public HotelRoomResponse archive(Partner partner, UUID roomId) {
        HotelRoom room = requireOwnedRoom(partner, roomId);
        room.setActive(false);
        room.setVisible(false);
        return withImages(roomRepository.save(room));
    }

    @Transactional
    public HotelRoomResponse restore(Partner partner, UUID roomId) {
        HotelRoom room = requireOwnedRoom(partner, roomId);
        room.setActive(true);
        room.setVisible(true);
        return withImages(roomRepository.save(room));
    }

    @Transactional
    public HotelRoomResponse setVisibility(Partner partner, UUID roomId, boolean visible) {
        HotelRoom room = requireOwnedRoom(partner, roomId);
        room.setVisible(visible);
        return withImages(roomRepository.save(room));
    }

    @Transactional
    public HotelRoomResponse duplicate(Partner partner, UUID roomId) {
        HotelRoom src = requireOwnedRoom(partner, roomId);
        HotelRoom copy = HotelRoom.builder()
                .hotel(src.getHotel())
                .name(src.getName() + " (Copy)")
                .category(src.getCategory())
                .description(src.getDescription())
                .adults(src.getAdults())
                .children(src.getChildren())
                .maxGuests(src.getMaxGuests())
                .beds(src.getBeds())
                .bathrooms(src.getBathrooms())
                .areaSqft(src.getAreaSqft())
                .smokingAllowed(src.isSmokingAllowed())
                .currency(src.getCurrency())
                .basePrice(src.getBasePrice())
                .weekendPrice(src.getWeekendPrice())
                .seasonalPrice(src.getSeasonalPrice())
                .extraBedPrice(src.getExtraBedPrice())
                .extraGuestPrice(src.getExtraGuestPrice())
                .securityDeposit(src.getSecurityDeposit())
                .discountPercent(src.getDiscountPercent())
                .quantity(src.getQuantity())
                .availableQuantity(src.getAvailableQuantity())
                .minStayNights(src.getMinStayNights())
                .maxStayNights(src.getMaxStayNights())
                .amenities(src.getAmenities())
                .visible(false)
                .active(true)
                .build();
        return withImages(roomRepository.save(copy));
    }

    public HotelRoom requireOwnedRoom(Partner partner, UUID roomId) {
        HotelRoom room = roomRepository.findByIdAndDeletedFalse(roomId)
                .orElseThrow(() -> new BookingException("Room not found", HttpStatus.NOT_FOUND));
        if (!room.getHotel().getPartner().getId().equals(partner.getId())) {
            throw new BookingException("You do not own this room", HttpStatus.FORBIDDEN);
        }
        return room;
    }

    private HotelRoomResponse withImages(HotelRoom room) {
        List<PropertyImage> images = imageRepository.findByOwnerTypeAndOwnerIdAndDeletedFalseOrderBySortOrderAsc(
                PropertyImageService.OWNER_HOTEL_ROOM, room.getId());
        return mapper.toRoom(room, images);
    }

    private void apply(HotelRoom room, HotelRoomUpsertRequest req) {
        if (req.getMaxGuests() < req.getAdults() + req.getChildren()) {
            throw new BookingException("Max guests cannot be less than adults + children", HttpStatus.BAD_REQUEST);
        }
        if (req.getMaxStayNights() != null && req.getMaxStayNights() < req.getMinStayNights()) {
            throw new BookingException("Max stay cannot be less than min stay", HttpStatus.BAD_REQUEST);
        }
        room.setName(req.getName());
        room.setCategory(req.getCategory());
        room.setDescription(req.getDescription());
        room.setAdults(req.getAdults());
        room.setChildren(req.getChildren());
        room.setMaxGuests(req.getMaxGuests());
        room.setBeds(req.getBeds());
        room.setBathrooms(req.getBathrooms());
        room.setAreaSqft(req.getAreaSqft());
        room.setSmokingAllowed(req.isSmokingAllowed());
        room.setCurrency(req.getCurrency() == null || req.getCurrency().isBlank() ? "INR" : req.getCurrency());
        room.setBasePrice(req.getBasePrice());
        room.setWeekendPrice(req.getWeekendPrice());
        room.setSeasonalPrice(req.getSeasonalPrice());
        room.setExtraBedPrice(req.getExtraBedPrice());
        room.setExtraGuestPrice(req.getExtraGuestPrice());
        room.setSecurityDeposit(req.getSecurityDeposit());
        room.setDiscountPercent(req.getDiscountPercent() == null ? BigDecimal.ZERO : req.getDiscountPercent());
        room.setQuantity(req.getQuantity());
        // Base open count equals total quantity; per-date bookings/blocks reduce live availability.
        room.setAvailableQuantity(req.getQuantity());
        room.setMinStayNights(req.getMinStayNights());
        room.setMaxStayNights(req.getMaxStayNights());
        room.setAmenities(mapper.listToCsv(amenityService.normalizeAndRegister(req.getAmenities())));
        if (req.getVisible() != null) {
            room.setVisible(req.getVisible());
        }
    }
}
