package com.explorenext.trip.service;

import com.explorenext.trip.dto.request.*;
import com.explorenext.trip.dto.response.*;
import com.explorenext.trip.entity.*;
import com.explorenext.trip.enums.TripStatus;
import com.explorenext.trip.exception.TripException;
import com.explorenext.trip.security.SecurityUtils;
import com.explorenext.trip.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.HashSet;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class TripService {
    private static final int FREE_SAVED_TRIPS_LIMIT = 3;

    private final TripRepository tripRepository;
    private final TripMemberRepository memberRepository;
    private final TripTransportRepository transportRepository;
    private final ItineraryDayRepository itineraryDayRepository;
    private final SavedMemberService savedMemberService;
    private final BudgetEngineService budgetEngineService;
    private final TripMapper tripMapper;

    @Transactional
    public TripResponse create(UUID ownerId, CreateTripRequest req) {
        if (req.getEndDate().isBefore(req.getStartDate())) {
            throw new TripException("End date must be on or after start date", HttpStatus.BAD_REQUEST);
        }
        if (!SecurityUtils.isPremium()) {
            enforceFreeTripLimit(ownerId);
        }
        Trip trip = Trip.builder()
                .ownerUserId(ownerId)
                .title(req.getTitle())
                .status(TripStatus.DRAFT)
                .destinationCity(req.getDestinationCity())
                .destinationDistrict(req.getDestinationDistrict())
                .destinationState(req.getDestinationState())
                .destinationCountry(req.getDestinationCountry() != null ? req.getDestinationCountry() : "India")
                .destinationLat(req.getDestinationLat())
                .destinationLng(req.getDestinationLng())
                .startDate(req.getStartDate())
                .endDate(req.getEndDate())
                .startTime(req.getStartTime())
                .budgetAmount(req.getBudgetAmount())
                .budgetType(req.getBudgetType())
                .memberCount(req.getMemberCount())
                .preferenceSlugs(req.getPreferenceSlugs() != null ? new HashSet<>(req.getPreferenceSlugs()) : new HashSet<>())
                .shareToken(UUID.randomUUID().toString().replace("-", ""))
                .build();

        TripDestination dest = TripDestination.builder()
                .trip(trip)
                .city(req.getDestinationCity())
                .district(req.getDestinationDistrict())
                .state(req.getDestinationState())
                .country(trip.getDestinationCountry())
                .latitude(req.getDestinationLat())
                .longitude(req.getDestinationLng())
                .build();
        trip.setDestination(dest);

        trip = tripRepository.save(trip);
        budgetEngineService.calculateAndSave(trip);
        return tripMapper.toSummary(trip);
    }

    @Transactional(readOnly = true)
    public PageResponse<TripResponse> list(UUID ownerId, int page, int size) {
        var p = tripRepository.findByOwnerUserIdAndDeletedFalseOrderByCreatedAtDesc(ownerId, PageRequest.of(page, size));
        return PageResponse.from(p.map(tripMapper::toSummary));
    }

    @Transactional(readOnly = true)
    public PageResponse<TripResponse> history(UUID ownerId, int page, int size) {
        var p = tripRepository.findByOwnerUserIdAndStatusInAndDeletedFalseOrderByUpdatedAtDesc(
                ownerId, List.of(TripStatus.COMPLETED, TripStatus.CANCELLED), PageRequest.of(page, size));
        return PageResponse.from(p.map(tripMapper::toSummary));
    }

    @Transactional
    public TripDetailResponse getDetail(UUID tripId, UUID ownerId) {
        Trip trip = loadOwned(tripId, ownerId);
        if (trip.getShareToken() == null || trip.getShareToken().isBlank()) {
            trip.setShareToken(UUID.randomUUID().toString().replace("-", ""));
            trip = tripRepository.save(trip);
        }
        BudgetAnalysisResponse budget = null;
        if (trip.getBudgetEstimation() != null) {
            budget = tripMapper.toBudget(trip.getBudgetEstimation(), trip);
        }
        ItineraryResponse itinerary = null;
        if (!itineraryDayRepository.findByTripIdAndDeletedFalseOrderByDayNumberAsc(trip.getId()).isEmpty()) {
            itinerary = tripMapper.toItinerary(trip);
        }
        return tripMapper.toDetail(trip, budget, itinerary);
    }

    @Transactional(readOnly = true)
    public TripResponse getSummary(UUID tripId, UUID ownerId) {
        return tripMapper.toSummary(loadOwned(tripId, ownerId));
    }

    @Transactional
    public TripResponse update(UUID tripId, UUID ownerId, CreateTripRequest req) {
        Trip trip = loadOwned(tripId, ownerId);
        if (req.getTitle() != null) {
            trip.setTitle(req.getTitle());
        }
        trip.setDestinationCity(req.getDestinationCity());
        trip.setDestinationDistrict(req.getDestinationDistrict());
        trip.setDestinationState(req.getDestinationState());
        trip.setStartDate(req.getStartDate());
        trip.setEndDate(req.getEndDate());
        trip.setStartTime(req.getStartTime());
        trip.setBudgetAmount(req.getBudgetAmount());
        trip.setBudgetType(req.getBudgetType());
        trip.setMemberCount(req.getMemberCount());
        if (req.getPreferenceSlugs() != null) {
            trip.setPreferenceSlugs(new HashSet<>(req.getPreferenceSlugs()));
        }
        tripRepository.save(trip);
        budgetEngineService.calculateAndSave(trip);
        return tripMapper.toSummary(trip);
    }

    @Transactional
    public void delete(UUID tripId, UUID ownerId) {
        Trip trip = loadOwned(tripId, ownerId);
        if (trip.getStatus() == TripStatus.ACTIVE || trip.getStatus() == TripStatus.COMPLETED) {
            throw new TripException("Cannot delete a trip that is in progress or completed", HttpStatus.CONFLICT);
        }
        trip.setDeleted(true);
        trip.setDeletedAt(Instant.now());
        tripRepository.save(trip);
    }

    @Transactional
    public TripResponse duplicate(UUID tripId, UUID ownerId) {
        enforceFreeTripLimit(ownerId);
        Trip source = loadOwned(tripId, ownerId);
        Trip copy = Trip.builder()
                .ownerUserId(ownerId)
                .title((source.getTitle() != null ? source.getTitle() : "Trip") + " (copy)")
                .status(TripStatus.DRAFT)
                .destinationCity(source.getDestinationCity())
                .destinationDistrict(source.getDestinationDistrict())
                .destinationState(source.getDestinationState())
                .destinationCountry(source.getDestinationCountry())
                .destinationLat(source.getDestinationLat())
                .destinationLng(source.getDestinationLng())
                .startDate(source.getStartDate())
                .endDate(source.getEndDate())
                .startTime(source.getStartTime())
                .budgetAmount(source.getBudgetAmount())
                .budgetType(source.getBudgetType())
                .memberCount(source.getMemberCount())
                .preferenceSlugs(new HashSet<>(source.getPreferenceSlugs()))
                .duplicatedFromTripId(source.getId())
                .build();
        copy = tripRepository.save(copy);
        for (TripMember m : memberRepository.findByTripIdAndDeletedFalseOrderByCreatedAtAsc(source.getId())) {
            TripMember nm = TripMember.builder()
                    .trip(copy)
                    .savedMemberId(m.getSavedMemberId())
                    .fullName(m.getFullName())
                    .idProofType(m.getIdProofType())
                    .idNumber(m.getIdNumber())
                    .age(m.getAge())
                    .gender(m.getGender())
                    .build();
            copy.getMembers().add(nm);
        }
        memberRepository.saveAll(copy.getMembers());
        budgetEngineService.calculateAndSave(copy);
        return tripMapper.toSummary(copy);
    }

    @Transactional
    public TripDetailResponse.MemberSummary addMember(UUID tripId, UUID ownerId, AddTripMemberRequest req) {
        Trip trip = loadOwned(tripId, ownerId);
        if (req.getSavedMemberId() != null) {
            SavedTripMember saved = savedMemberService.get(ownerId, req.getSavedMemberId());
            UUID linkedUserId = req.getLinkedUserId() != null ? req.getLinkedUserId() : saved.getLinkedUserId();
            TripMember m = TripMember.builder()
                    .trip(trip)
                    .savedMemberId(saved.getId())
                    .linkedUserId(linkedUserId)
                    .fullName(saved.getFullName())
                    .idProofType(saved.getIdProofType())
                    .idNumber(saved.getIdNumber())
                    .idProofUrl(saved.getIdProofUrl())
                    .age(saved.getAge())
                    .gender(saved.getGender())
                    .build();
            memberRepository.save(m);
            trip.setMemberCount((int) memberRepository.findByTripIdAndDeletedFalseOrderByCreatedAtAsc(tripId).size());
            return toMemberSummary(m);
        }
        TripMember m = TripMember.builder()
                .trip(trip)
                .linkedUserId(req.getLinkedUserId())
                .fullName(req.getFullName())
                .idProofType(req.getIdProofType())
                .idNumber(req.getIdNumber())
                .age(req.getAge())
                .gender(req.getGender())
                .build();
        memberRepository.save(m);
        trip.setMemberCount((int) memberRepository.findByTripIdAndDeletedFalseOrderByCreatedAtAsc(tripId).size());
        return toMemberSummary(m);
    }

    @Transactional
    public void removeMember(UUID tripId, UUID ownerId, UUID memberId) {
        loadOwned(tripId, ownerId);
        TripMember m = memberRepository.findByIdAndTripIdAndDeletedFalse(memberId, tripId)
                .orElseThrow(() -> new TripException("Member not found", HttpStatus.NOT_FOUND));
        m.setDeleted(true);
        m.setDeletedAt(Instant.now());
        memberRepository.save(m);
    }

    @Transactional
    public void setTransport(UUID tripId, UUID ownerId, TripTransportRequest req) {
        Trip trip = loadOwned(tripId, ownerId);
        TripTransport transport = trip.getTransport();
        if (transport == null) {
            transport = TripTransport.builder().trip(trip).build();
            trip.setTransport(transport);
        }
        transport.setTransportType(req.getTransportType());
        transport.setPreferred(req.isPreferred());
        transport.setEstimatedCost(req.getEstimatedCost());
        transport.setEstimatedDurationMinutes(req.getEstimatedDurationMinutes());
        transport.setComfortLevel(req.getComfortLevel());
        transport.setFuelCostPerKm(req.getFuelCostPerKm());
        transport.setTollEstimate(req.getTollEstimate());
        transport.setParkingEstimate(req.getParkingEstimate());
        transport.setPersonalVehiclePlate(req.getPersonalVehiclePlate());
        transportRepository.save(transport);
        budgetEngineService.calculateAndSave(trip);
    }

    @Transactional(readOnly = true)
    public BudgetAnalysisResponse getBudget(UUID tripId, UUID ownerId) {
        Trip trip = loadOwned(tripId, ownerId);
        if (trip.getBudgetEstimation() == null) {
            return budgetEngineService.calculateAndSave(trip);
        }
        return tripMapper.toBudget(trip.getBudgetEstimation(), trip);
    }

    @Transactional
    public BudgetAnalysisResponse recalculateBudget(UUID tripId, UUID ownerId) {
        Trip trip = loadOwned(tripId, ownerId);
        return budgetEngineService.calculateAndSave(trip);
    }

    @Transactional(readOnly = true)
    public TripDetailResponse getByShareToken(String token) {
        Trip trip = tripRepository.findByShareTokenAndDeletedFalse(token)
                .orElseThrow(() -> new TripException("Shared trip not found", HttpStatus.NOT_FOUND));
        ItineraryResponse itinerary = itineraryDayRepository.findByTripIdAndDeletedFalseOrderByDayNumberAsc(trip.getId()).isEmpty()
                ? null : tripMapper.toItinerary(trip);
        return tripMapper.toDetail(trip, null, itinerary);
    }

    private void enforceFreeTripLimit(UUID ownerId) {
        long existing = tripRepository.countByOwnerUserIdAndDeletedFalse(ownerId);
        if (existing >= FREE_SAVED_TRIPS_LIMIT) {
            throw new TripException(
                    "Free plan allows up to " + FREE_SAVED_TRIPS_LIMIT + " saved trips. Upgrade to Premium for unlimited trips.",
                    HttpStatus.FORBIDDEN);
        }
    }

    private Trip loadOwned(UUID tripId, UUID ownerId) {
        return tripRepository.findByIdAndOwnerUserIdAndDeletedFalse(tripId, ownerId)
                .orElseThrow(() -> new TripException("Trip not found", HttpStatus.NOT_FOUND));
    }

    private static TripDetailResponse.MemberSummary toMemberSummary(TripMember m) {
        return TripDetailResponse.MemberSummary.builder()
                .id(m.getId())
                .fullName(m.getFullName())
                .age(m.getAge())
                .gender(m.getGender())
                .idProofUploaded(m.getIdProofUrl() != null && !m.getIdProofUrl().isBlank())
                .build();
    }
}
