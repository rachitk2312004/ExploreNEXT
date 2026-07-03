package com.explorenext.booking.service;

import com.explorenext.booking.dto.request.HostelBedUpsertRequest;
import com.explorenext.booking.dto.request.HostelDormUpsertRequest;
import com.explorenext.booking.dto.request.HostelPrivateRoomUpsertRequest;
import com.explorenext.booking.dto.response.HostelBedResponse;
import com.explorenext.booking.dto.response.HostelDormResponse;
import com.explorenext.booking.dto.response.HostelPrivateRoomResponse;
import com.explorenext.booking.entity.*;
import com.explorenext.booking.enums.BedStatus;
import com.explorenext.booking.exception.BookingException;
import com.explorenext.booking.repository.HostelBedRepository;
import com.explorenext.booking.repository.HostelDormRepository;
import com.explorenext.booking.repository.HostelPrivateRoomRepository;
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

/** CRUD for dorms, beds, and private rooms with partner ownership enforcement. */
@Service
@RequiredArgsConstructor
public class HostelInventoryService {
    private final HostelDormRepository dormRepository;
    private final HostelBedRepository bedRepository;
    private final HostelPrivateRoomRepository privateRoomRepository;
    private final PropertyImageRepository imageRepository;
    private final HostelService hostelService;
    private final AmenityService amenityService;
    private final HostelMapper mapper;
    private final HotelMapper hotelMapper;

    // ── Dorms ─────────────────────────────────────────────────────────────────

    public List<HostelDormResponse> listDorms(Partner partner, UUID hostelId) {
        hostelService.requireOwned(partner, hostelId);
        return hostelService.dormResponses(hostelId);
    }

    @Transactional
    public HostelDormResponse createDorm(Partner partner, UUID hostelId, HostelDormUpsertRequest req) {
        Hostel hostel = hostelService.requireOwned(partner, hostelId);
        amenityService.requireValid(req.getAmenities());
        HostelDorm dorm = HostelDorm.builder().hostel(hostel).build();
        applyDorm(dorm, req);
        dorm = dormRepository.save(dorm);
        if (Boolean.TRUE.equals(req.getAutoGenerateBeds())) {
            for (int i = 1; i <= req.getCapacity(); i++) {
                bedRepository.save(HostelBed.builder()
                        .dorm(dorm).label("Bed " + i).status(BedStatus.AVAILABLE).build());
            }
        }
        return dormResponse(dorm);
    }

    @Transactional
    public HostelDormResponse updateDorm(Partner partner, UUID dormId, HostelDormUpsertRequest req) {
        amenityService.requireValid(req.getAmenities());
        HostelDorm dorm = requireOwnedDorm(partner, dormId);
        applyDorm(dorm, req);
        return dormResponse(dormRepository.save(dorm));
    }

    @Transactional
    public void deleteDorm(Partner partner, UUID dormId) {
        HostelDorm dorm = requireOwnedDorm(partner, dormId);
        Instant now = Instant.now();
        for (HostelBed bed : bedRepository.findByDorm_IdAndDeletedFalseOrderByCreatedAtAsc(dormId)) {
            bed.setDeleted(true);
            bed.setDeletedAt(now);
            bedRepository.save(bed);
        }
        dorm.setDeleted(true);
        dorm.setDeletedAt(now);
        dormRepository.save(dorm);
    }

    @Transactional
    public HostelDormResponse setDormVisibility(Partner partner, UUID dormId, boolean visible) {
        HostelDorm dorm = requireOwnedDorm(partner, dormId);
        dorm.setVisible(visible);
        return dormResponse(dormRepository.save(dorm));
    }

    // ── Beds ──────────────────────────────────────────────────────────────────

    public List<HostelBedResponse> listBeds(Partner partner, UUID dormId) {
        HostelDorm dorm = requireOwnedDorm(partner, dormId);
        return bedRepository.findByDorm_IdAndDeletedFalseOrderByCreatedAtAsc(dormId).stream()
                .map(b -> mapper.toBed(b, dorm.getPricePerBed())).collect(Collectors.toList());
    }

    @Transactional
    public HostelBedResponse createBed(Partner partner, UUID dormId, HostelBedUpsertRequest req) {
        HostelDorm dorm = requireOwnedDorm(partner, dormId);
        HostelBed bed = HostelBed.builder().dorm(dorm).build();
        applyBed(bed, req);
        return mapper.toBed(bedRepository.save(bed), dorm.getPricePerBed());
    }

    @Transactional
    public HostelBedResponse updateBed(Partner partner, UUID bedId, HostelBedUpsertRequest req) {
        HostelBed bed = requireOwnedBed(partner, bedId);
        applyBed(bed, req);
        return mapper.toBed(bedRepository.save(bed), bed.getDorm().getPricePerBed());
    }

    @Transactional
    public void deleteBed(Partner partner, UUID bedId) {
        HostelBed bed = requireOwnedBed(partner, bedId);
        bed.setDeleted(true);
        bed.setDeletedAt(Instant.now());
        bedRepository.save(bed);
    }

    @Transactional
    public HostelBedResponse setBedStatus(Partner partner, UUID bedId, BedStatus status) {
        HostelBed bed = requireOwnedBed(partner, bedId);
        bed.setStatus(status);
        return mapper.toBed(bedRepository.save(bed), bed.getDorm().getPricePerBed());
    }

    // ── Private rooms ───────────────────────────────────────────────────────

    public List<HostelPrivateRoomResponse> listPrivateRooms(Partner partner, UUID hostelId) {
        hostelService.requireOwned(partner, hostelId);
        return hostelService.privateRoomResponses(hostelId);
    }

    @Transactional
    public HostelPrivateRoomResponse createPrivateRoom(Partner partner, UUID hostelId, HostelPrivateRoomUpsertRequest req) {
        Hostel hostel = hostelService.requireOwned(partner, hostelId);
        amenityService.requireValid(req.getAmenities());
        HostelPrivateRoom room = HostelPrivateRoom.builder().hostel(hostel).build();
        applyPrivateRoom(room, req);
        return privateRoomResponse(privateRoomRepository.save(room));
    }

    @Transactional
    public HostelPrivateRoomResponse updatePrivateRoom(Partner partner, UUID roomId, HostelPrivateRoomUpsertRequest req) {
        amenityService.requireValid(req.getAmenities());
        HostelPrivateRoom room = requireOwnedPrivateRoom(partner, roomId);
        applyPrivateRoom(room, req);
        return privateRoomResponse(privateRoomRepository.save(room));
    }

    @Transactional
    public void deletePrivateRoom(Partner partner, UUID roomId) {
        HostelPrivateRoom room = requireOwnedPrivateRoom(partner, roomId);
        room.setDeleted(true);
        room.setDeletedAt(Instant.now());
        privateRoomRepository.save(room);
    }

    @Transactional
    public HostelPrivateRoomResponse setPrivateRoomVisibility(Partner partner, UUID roomId, boolean visible) {
        HostelPrivateRoom room = requireOwnedPrivateRoom(partner, roomId);
        room.setVisible(visible);
        return privateRoomResponse(privateRoomRepository.save(room));
    }

    // ── Ownership helpers ─────────────────────────────────────────────────────

    public HostelDorm requireOwnedDorm(Partner partner, UUID dormId) {
        HostelDorm dorm = dormRepository.findByIdAndDeletedFalse(dormId)
                .orElseThrow(() -> new BookingException("Dorm not found", HttpStatus.NOT_FOUND));
        if (!dorm.getHostel().getPartner().getId().equals(partner.getId())) {
            throw new BookingException("You do not own this dorm", HttpStatus.FORBIDDEN);
        }
        return dorm;
    }

    public HostelBed requireOwnedBed(Partner partner, UUID bedId) {
        HostelBed bed = bedRepository.findByIdAndDeletedFalse(bedId)
                .orElseThrow(() -> new BookingException("Bed not found", HttpStatus.NOT_FOUND));
        if (!bed.getDorm().getHostel().getPartner().getId().equals(partner.getId())) {
            throw new BookingException("You do not own this bed", HttpStatus.FORBIDDEN);
        }
        return bed;
    }

    public HostelPrivateRoom requireOwnedPrivateRoom(Partner partner, UUID roomId) {
        HostelPrivateRoom room = privateRoomRepository.findByIdAndDeletedFalse(roomId)
                .orElseThrow(() -> new BookingException("Private room not found", HttpStatus.NOT_FOUND));
        if (!room.getHostel().getPartner().getId().equals(partner.getId())) {
            throw new BookingException("You do not own this room", HttpStatus.FORBIDDEN);
        }
        return room;
    }

    // ── apply / build ─────────────────────────────────────────────────────────

    private HostelDormResponse dormResponse(HostelDorm dorm) {
        return mapper.toDorm(dorm, bedRepository.findByDorm_IdAndDeletedFalseOrderByCreatedAtAsc(dorm.getId()));
    }

    private HostelPrivateRoomResponse privateRoomResponse(HostelPrivateRoom room) {
        return mapper.toPrivateRoom(room, imageRepository.findByOwnerTypeAndOwnerIdAndDeletedFalseOrderBySortOrderAsc(
                PropertyImageService.OWNER_HOSTEL_PRIVATE_ROOM, room.getId()));
    }

    private void applyDorm(HostelDorm dorm, HostelDormUpsertRequest req) {
        if (req.getMaxStayNights() != null && req.getMaxStayNights() < req.getMinStayNights()) {
            throw new BookingException("Max stay cannot be less than min stay", HttpStatus.BAD_REQUEST);
        }
        dorm.setName(req.getName());
        dorm.setDescription(req.getDescription());
        dorm.setGenderPolicy(req.getGenderPolicy());
        dorm.setCapacity(req.getCapacity());
        dorm.setPricePerBed(req.getPricePerBed());
        dorm.setWeekendPrice(req.getWeekendPrice());
        dorm.setSeasonalPrice(req.getSeasonalPrice());
        dorm.setDiscountPercent(req.getDiscountPercent() == null ? BigDecimal.ZERO : req.getDiscountPercent());
        dorm.setCurrency(req.getCurrency() == null || req.getCurrency().isBlank() ? "INR" : req.getCurrency());
        dorm.setMinStayNights(req.getMinStayNights());
        dorm.setMaxStayNights(req.getMaxStayNights());
        dorm.setAmenities(hotelMapper.listToCsv(amenityService.normalizeAndRegister(req.getAmenities())));
        if (req.getVisible() != null) {
            dorm.setVisible(req.getVisible());
        }
    }

    private void applyBed(HostelBed bed, HostelBedUpsertRequest req) {
        bed.setLabel(req.getLabel());
        if (req.getStatus() != null) {
            bed.setStatus(req.getStatus());
        }
        bed.setPrice(req.getPrice());
    }

    private void applyPrivateRoom(HostelPrivateRoom room, HostelPrivateRoomUpsertRequest req) {
        if (req.getMaxStayNights() != null && req.getMaxStayNights() < req.getMinStayNights()) {
            throw new BookingException("Max stay cannot be less than min stay", HttpStatus.BAD_REQUEST);
        }
        room.setName(req.getName());
        room.setDescription(req.getDescription());
        room.setRoomType(req.getRoomType());
        room.setMaxGuests(req.getMaxGuests());
        room.setBasePrice(req.getBasePrice());
        room.setWeekendPrice(req.getWeekendPrice());
        room.setSeasonalPrice(req.getSeasonalPrice());
        room.setDiscountPercent(req.getDiscountPercent() == null ? BigDecimal.ZERO : req.getDiscountPercent());
        room.setCurrency(req.getCurrency() == null || req.getCurrency().isBlank() ? "INR" : req.getCurrency());
        room.setMinStayNights(req.getMinStayNights());
        room.setMaxStayNights(req.getMaxStayNights());
        room.setAmenities(hotelMapper.listToCsv(amenityService.normalizeAndRegister(req.getAmenities())));
        room.setQuantity(req.getQuantity());
        room.setAvailableQuantity(req.getQuantity());
        if (req.getVisible() != null) {
            room.setVisible(req.getVisible());
        }
    }
}
