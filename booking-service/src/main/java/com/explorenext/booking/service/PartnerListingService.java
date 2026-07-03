package com.explorenext.booking.service;

import com.explorenext.booking.dto.request.*;
import com.explorenext.booking.dto.response.InventoryDetailResponse;
import com.explorenext.booking.dto.response.PageResponse;
import com.explorenext.booking.entity.Inventory;
import com.explorenext.booking.entity.Partner;
import com.explorenext.booking.enums.InventoryStatus;
import com.explorenext.booking.exception.BookingException;
import com.explorenext.booking.repository.InventoryRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.util.UUID;

@Service
@RequiredArgsConstructor
public class PartnerListingService {
    private final InventoryRepository inventoryRepository;
    private final InventoryService inventoryService;
    private final PartnerService partnerService;
    private final BookingMapper mapper;

    @Transactional(readOnly = true)
    public PageResponse<InventoryDetailResponse> list(Partner partner, PartnerPageRequest req) {
        var page = inventoryRepository.findByPartnerFiltered(
                partner.getId(),
                req.getStatus(),
                req.normalizedSearch(),
                req.getCity(),
                req.getCategory(),
                req.toPageable());
        return PageResponse.from(page.map(mapper::toDetail));
    }

    @Transactional(readOnly = true)
    public InventoryDetailResponse getById(Partner partner, UUID listingId) {
        return mapper.toDetail(requireOwned(partner, listingId));
    }

    @Transactional
    public InventoryDetailResponse create(Partner partner, CreateInventoryRequest req, UUID userId) {
        return inventoryService.create(req, userId);
    }

    @Transactional
    public InventoryDetailResponse update(Partner partner, UUID listingId, UpdateInventoryRequest req, UUID userId) {
        requireOwned(partner, listingId);
        return inventoryService.update(listingId, req, userId);
    }

    @Transactional
    public void delete(Partner partner, UUID listingId, UUID userId) {
        requireOwned(partner, listingId);
        inventoryService.delete(listingId, userId);
    }

    @Transactional
    public InventoryDetailResponse updateStatus(Partner partner, UUID listingId,
                                                UpdateListingStatusRequest req, UUID userId) {
        requireOwned(partner, listingId);
        UpdateInventoryRequest update = new UpdateInventoryRequest();
        update.setStatus(req.getStatus());
        return inventoryService.update(listingId, update, userId);
    }

    @Transactional
    public InventoryDetailResponse uploadMedia(Partner partner, UUID listingId,
                                               MultipartFile file, int order, UUID userId) {
        requireOwned(partner, listingId);
        inventoryService.uploadMedia(listingId, file, order, userId);
        return getById(partner, listingId);
    }

    @Transactional
    public InventoryDetailResponse addAvailability(Partner partner, UUID listingId,
                                                   AvailabilitySlotRequest req, UUID userId) {
        requireOwned(partner, listingId);
        inventoryService.addAvailabilitySlot(listingId, req, userId);
        return getById(partner, listingId);
    }

    private Inventory requireOwned(Partner partner, UUID listingId) {
        Inventory inventory = inventoryRepository.findByIdAndDeletedFalse(listingId)
                .orElseThrow(() -> new BookingException("Listing not found", HttpStatus.NOT_FOUND));
        if (!inventory.getPartner().getId().equals(partner.getId())) {
            throw new BookingException("Not authorized for this listing", HttpStatus.FORBIDDEN);
        }
        if (inventory.getPartner().getStatus() == com.explorenext.booking.enums.PartnerStatus.REJECTED
                || inventory.getPartner().getStatus() == com.explorenext.booking.enums.PartnerStatus.SUSPENDED) {
            throw new BookingException("Partner account is not active", HttpStatus.FORBIDDEN);
        }
        return inventory;
    }
}
