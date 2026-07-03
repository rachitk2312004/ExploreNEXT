package com.explorenext.booking.service;

import com.cloudinary.Cloudinary;
import com.cloudinary.utils.ObjectUtils;
import com.explorenext.booking.config.AppProperties;
import com.explorenext.booking.dto.request.*;
import com.explorenext.booking.dto.response.*;
import com.explorenext.booking.entity.*;
import com.explorenext.booking.enums.InventoryStatus;
import com.explorenext.booking.exception.BookingException;
import com.explorenext.booking.repository.InventoryAvailabilityRepository;
import com.explorenext.booking.repository.InventoryMediaRepository;
import com.explorenext.booking.repository.InventoryRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.time.Instant;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class InventoryService {
    private final InventoryRepository inventoryRepository;
    private final InventoryMediaRepository mediaRepository;
    private final InventoryAvailabilityRepository availabilityRepository;
    private final PartnerService partnerService;
    private final BookingMapper mapper;
    private final AppProperties props;
    private final AvailabilitySyncService availabilitySyncService;

    public PageResponse<InventoryCardResponse> search(InventorySearchRequest req) {
        var page = inventoryRepository.search(req.getCity(), req.getType(), req.getMinPrice(), req.getMaxPrice(),
                InventoryStatus.ACTIVE, PageRequest.of(req.getPage(), req.getSize(), Sort.by("createdAt").descending()));
        return PageResponse.from(page.map(mapper::toCard));
    }

    public InventoryDetailResponse getById(UUID id) {
        Inventory inventory = inventoryRepository.findByIdAndDeletedFalse(id)
                .orElseThrow(() -> new BookingException("Inventory not found", HttpStatus.NOT_FOUND));
        return mapper.toDetail(inventory);
    }

    @Transactional
    public InventoryDetailResponse create(CreateInventoryRequest req, UUID userId) {
        Partner partner = partnerService.requirePartnerForInventory(userId);
        String slug = toSlug(req.getName());
        if (inventoryRepository.existsBySlugAndDeletedFalse(slug)) {
            throw new BookingException("Inventory slug already exists", HttpStatus.CONFLICT);
        }
        Inventory inventory = Inventory.builder()
                .partner(partner)
                .name(req.getName())
                .slug(slug)
                .description(req.getDescription())
                .inventoryType(req.getInventoryType())
                .status(req.getStatus() != null ? req.getStatus() : InventoryStatus.ACTIVE)
                .city(req.getCity())
                .state(req.getState())
                .country(req.getCountry() != null ? req.getCountry() : "India")
                .address(req.getAddress())
                .latitude(req.getLatitude())
                .longitude(req.getLongitude())
                .basePrice(req.getBasePrice())
                .currency(req.getCurrency() != null ? req.getCurrency() : "INR")
                .capacity(req.getCapacity() != null ? req.getCapacity() : 1)
                .amenities(req.getAmenities())
                .rules(req.getRules())
                .build();
        return mapper.toDetail(inventoryRepository.save(inventory));
    }

    @Transactional
    public InventoryDetailResponse update(UUID id, UpdateInventoryRequest req, UUID userId) {
        Inventory inventory = requireOwnedInventory(id, userId);
        if (req.getName() != null) inventory.setName(req.getName());
        if (req.getDescription() != null) inventory.setDescription(req.getDescription());
        if (req.getInventoryType() != null) inventory.setInventoryType(req.getInventoryType());
        if (req.getStatus() != null) inventory.setStatus(req.getStatus());
        if (req.getCity() != null) inventory.setCity(req.getCity());
        if (req.getState() != null) inventory.setState(req.getState());
        if (req.getAddress() != null) inventory.setAddress(req.getAddress());
        if (req.getLatitude() != null) inventory.setLatitude(req.getLatitude());
        if (req.getLongitude() != null) inventory.setLongitude(req.getLongitude());
        if (req.getBasePrice() != null) inventory.setBasePrice(req.getBasePrice());
        if (req.getCapacity() != null) inventory.setCapacity(req.getCapacity());
        if (req.getAmenities() != null) inventory.setAmenities(req.getAmenities());
        if (req.getRules() != null) inventory.setRules(req.getRules());
        return mapper.toDetail(inventoryRepository.save(inventory));
    }

    @Transactional
    public void delete(UUID id, UUID userId) {
        Inventory inventory = requireOwnedInventory(id, userId);
        inventory.setDeleted(true);
        inventory.setDeletedAt(Instant.now());
        inventoryRepository.save(inventory);
    }

    @Transactional
    public InventoryMediaResponse uploadMedia(UUID inventoryId, MultipartFile file, int order, UUID userId) {
        Inventory inventory = requireOwnedInventory(inventoryId, userId);
        if (mediaRepository.countByInventoryIdAndDeletedFalse(inventoryId) >= props.getUpload().getMaxMediaPerInventory()) {
            throw new BookingException("Maximum media limit reached", HttpStatus.BAD_REQUEST);
        }
        try {
            Cloudinary cloudinary = new Cloudinary(Map.of(
                    "cloud_name", props.getCloudinary().getCloudName(),
                    "api_key", props.getCloudinary().getApiKey(),
                    "api_secret", props.getCloudinary().getApiSecret()));
            @SuppressWarnings("unchecked")
            Map<String, Object> result = cloudinary.uploader().upload(file.getBytes(),
                    ObjectUtils.asMap("folder", "explorenext/inventories/" + inventoryId, "resource_type", "auto"));
            InventoryMedia media = InventoryMedia.builder()
                    .inventory(inventory)
                    .mediaUrl((String) result.get("secure_url"))
                    .publicId((String) result.get("public_id"))
                    .displayOrder(order)
                    .mediaType(file.getContentType() != null && file.getContentType().startsWith("video") ? "VIDEO" : "IMAGE")
                    .build();
            inventory.getMedia().add(media);
            return mapper.toMedia(mediaRepository.save(media));
        } catch (BookingException e) {
            throw e;
        } catch (Exception e) {
            throw new BookingException("Media upload failed", HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    @Transactional
    public AvailabilitySlotResponse addAvailabilitySlot(UUID inventoryId, AvailabilitySlotRequest req, UUID userId) {
        Inventory inventory = requireOwnedInventory(inventoryId, userId);
        InventoryAvailability slot = InventoryAvailability.builder()
                .inventory(inventory)
                .slotStart(req.getSlotStart())
                .slotEnd(req.getSlotEnd())
                .totalUnits(req.getTotalUnits())
                .priceOverride(req.getPriceOverride())
                .blocked(req.isBlocked())
                .build();
        inventory.getAvailabilitySlots().add(slot);
        InventoryAvailability saved = availabilityRepository.save(slot);
        availabilitySyncService.publishInventorySlots(inventoryId, inventory.getAvailabilitySlots());
        return mapper.toSlot(saved);
    }

    @Transactional(readOnly = true)
    public PageResponse<InventoryCardResponse> listByPartner(UUID userId, int page, int size) {
        partnerService.requirePartnerForInventory(userId);
        var result = inventoryRepository.findByPartnerUserIdAndDeletedFalse(userId,
                PageRequest.of(page, size, Sort.by("createdAt").descending()));
        return PageResponse.from(result.map(mapper::toCard));
    }

    private Inventory requireOwnedInventory(UUID id, UUID userId) {
        Inventory inventory = inventoryRepository.findByIdAndDeletedFalse(id)
                .orElseThrow(() -> new BookingException("Inventory not found", HttpStatus.NOT_FOUND));
        Partner partner = partnerService.requirePartnerForInventory(userId);
        if (!inventory.getPartner().getId().equals(partner.getId())) {
            throw new BookingException("Not authorized for this inventory", HttpStatus.FORBIDDEN);
        }
        return inventory;
    }

    private String toSlug(String name) {
        return name.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]+", "-").replaceAll("^-|-$", "")
                + "-" + UUID.randomUUID().toString().substring(0, 8);
    }
}
