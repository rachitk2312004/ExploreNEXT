package com.explorenext.booking.platform.service;

import com.explorenext.booking.enums.NotificationType;
import com.explorenext.booking.exception.BookingException;
import com.explorenext.booking.platform.dto.FeaturedListingResponse;
import com.explorenext.booking.platform.entity.FeaturedListing;
import com.explorenext.booking.platform.enums.PlatformEntityType;
import com.explorenext.booking.platform.repository.FeaturedListingRepository;
import com.explorenext.booking.platform.spi.OwnerResolverRegistry;
import com.explorenext.booking.service.NotificationService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Reusable promotion module: feature / unfeature / extend any listing and expose
 * the active-featured priority map that search ranking consults across verticals.
 */
@Service
@RequiredArgsConstructor
public class FeaturedListingService {
    private final FeaturedListingRepository repository;
    private final OwnerResolverRegistry ownerRegistry;
    private final NotificationService notificationService;

    @Transactional
    public FeaturedListingResponse feature(PlatformEntityType type, UUID entityId, Instant until, int priority) {
        FeaturedListing fl = repository.findByEntityTypeAndEntityIdAndDeletedFalse(type, entityId)
                .orElseGet(() -> FeaturedListing.builder().entityType(type).entityId(entityId).build());
        fl.setFeatured(true);
        fl.setFeaturedUntil(until);
        fl.setPriority(priority);
        fl = repository.save(fl);
        notifyOwner(type, entityId, NotificationType.LISTING_FEATURED, "Listing featured",
                ownerRegistry.displayName(type, entityId) + " is now featured on ExploreNext.");
        return toResponse(fl);
    }

    @Transactional
    public FeaturedListingResponse removeFeature(PlatformEntityType type, UUID entityId) {
        FeaturedListing fl = require(type, entityId);
        fl.setFeatured(false);
        fl.setFeaturedUntil(null);
        fl = repository.save(fl);
        notifyOwner(type, entityId, NotificationType.LISTING_UNFEATURED, "Listing unfeatured",
                ownerRegistry.displayName(type, entityId) + " is no longer featured.");
        return toResponse(fl);
    }

    @Transactional
    public FeaturedListingResponse extend(PlatformEntityType type, UUID entityId, Instant newUntil) {
        FeaturedListing fl = require(type, entityId);
        if (!fl.isFeatured()) {
            throw new BookingException("Listing is not currently featured", HttpStatus.BAD_REQUEST);
        }
        fl.setFeaturedUntil(newUntil);
        fl = repository.save(fl);
        notifyOwner(type, entityId, NotificationType.LISTING_FEATURED, "Feature extended",
                ownerRegistry.displayName(type, entityId) + " feature window was extended.");
        return toResponse(fl);
    }

    public List<FeaturedListingResponse> listActive(PlatformEntityType type) {
        return repository.findByEntityTypeAndFeaturedTrueAndDeletedFalse(type).stream()
                .filter(FeaturedListing::isActiveNow)
                .sorted((a, b) -> Integer.compare(b.getPriority(), a.getPriority()))
                .map(this::toResponse)
                .collect(Collectors.toList());
    }

    /** entityId → priority for currently-active featured listings of a type (search ranking). */
    public Map<UUID, Integer> activePriority(PlatformEntityType type) {
        Map<UUID, Integer> map = new HashMap<>();
        for (FeaturedListing fl : repository.findByEntityTypeAndFeaturedTrueAndDeletedFalse(type)) {
            if (fl.isActiveNow()) {
                map.put(fl.getEntityId(), fl.getPriority());
            }
        }
        return map;
    }

    private FeaturedListing require(PlatformEntityType type, UUID entityId) {
        return repository.findByEntityTypeAndEntityIdAndDeletedFalse(type, entityId)
                .orElseThrow(() -> new BookingException("Featured listing not found", HttpStatus.NOT_FOUND));
    }

    private void notifyOwner(PlatformEntityType type, UUID entityId, NotificationType notif, String title, String body) {
        ownerRegistry.ownerUserId(type, entityId)
                .ifPresent(userId -> notificationService.notify(userId, notif, title, body, entityId));
    }

    private FeaturedListingResponse toResponse(FeaturedListing fl) {
        return FeaturedListingResponse.builder()
                .id(fl.getId())
                .entityType(fl.getEntityType())
                .entityId(fl.getEntityId())
                .featured(fl.isFeatured())
                .active(fl.isActiveNow())
                .featuredUntil(fl.getFeaturedUntil())
                .priority(fl.getPriority())
                .createdAt(fl.getCreatedAt())
                .updatedAt(fl.getUpdatedAt())
                .build();
    }
}
