package com.explorenext.booking.service;

import com.explorenext.booking.dto.response.*;
import com.explorenext.booking.entity.*;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class BookingMapper {

    public PartnerResponse toPartnerResponse(Partner p) {
        return PartnerResponse.builder()
                .id(p.getId())
                .userId(p.getUserId())
                .businessName(p.getBusinessName())
                .partnerType(p.getPartnerType())
                .status(p.getStatus())
                .contactEmail(p.getContactEmail())
                .contactPhone(p.getContactPhone())
                .city(p.getCity())
                .state(p.getState())
                .country(p.getCountry())
                .rejectionReason(p.getRejectionReason())
                .approvedAt(p.getApprovedAt())
                .createdAt(p.getCreatedAt())
                .build();
    }

    public InventoryCardResponse toCard(Inventory i) {
        var media = i.getMedia() != null ? i.getMedia() : List.<InventoryMedia>of();
        String thumb = media.stream()
                .filter(m -> !m.isDeleted())
                .findFirst()
                .map(InventoryMedia::getMediaUrl)
                .orElse(null);
        return InventoryCardResponse.builder()
                .id(i.getId())
                .name(i.getName())
                .slug(i.getSlug())
                .inventoryType(i.getInventoryType())
                .status(i.getStatus())
                .city(i.getCity())
                .state(i.getState())
                .basePrice(i.getBasePrice())
                .currency(i.getCurrency())
                .capacity(i.getCapacity())
                .description(i.getDescription())
                .thumbnailUrl(thumb)
                .build();
    }

    public InventoryDetailResponse toDetail(Inventory i) {
        return InventoryDetailResponse.builder()
                .id(i.getId())
                .partnerId(i.getPartner().getId())
                .name(i.getName())
                .slug(i.getSlug())
                .description(i.getDescription())
                .inventoryType(i.getInventoryType())
                .status(i.getStatus())
                .city(i.getCity())
                .state(i.getState())
                .country(i.getCountry())
                .address(i.getAddress())
                .latitude(i.getLatitude())
                .longitude(i.getLongitude())
                .basePrice(i.getBasePrice())
                .currency(i.getCurrency())
                .capacity(i.getCapacity())
                .amenities(i.getAmenities())
                .media(i.getMedia().stream().filter(m -> !m.isDeleted()).map(this::toMedia).toList())
                .availability(i.getAvailabilitySlots().stream().filter(a -> !a.isDeleted()).map(this::toSlot).toList())
                .build();
    }

    public InventoryMediaResponse toMedia(InventoryMedia m) {
        return InventoryMediaResponse.builder()
                .id(m.getId())
                .mediaUrl(m.getMediaUrl())
                .mediaType(m.getMediaType())
                .displayOrder(m.getDisplayOrder())
                .build();
    }

    public AvailabilitySlotResponse toSlot(InventoryAvailability a) {
        return AvailabilitySlotResponse.builder()
                .id(a.getId())
                .slotStart(a.getSlotStart())
                .slotEnd(a.getSlotEnd())
                .totalUnits(a.getTotalUnits())
                .bookedUnits(a.getBookedUnits())
                .availableUnits(a.getTotalUnits() - a.getBookedUnits())
                .priceOverride(a.getPriceOverride())
                .blocked(a.isBlocked())
                .build();
    }

    public BookingResponse toBooking(Booking b) {
        List<BookingItemResponse> items = b.getItems().stream()
                .filter(i -> !i.isDeleted())
                .map(this::toItem)
                .toList();
        return BookingResponse.builder()
                .id(b.getId())
                .status(b.getStatus())
                .totalAmount(b.getTotalAmount())
                .currency(b.getCurrency())
                .checkIn(b.getCheckIn())
                .checkOut(b.getCheckOut())
                .guestCount(b.getGuestCount())
                .notes(b.getNotes())
                .confirmedAt(b.getConfirmedAt())
                .cancelledAt(b.getCancelledAt())
                .items(items)
                .build();
    }

    public BookingItemResponse toItem(BookingItem item) {
        return BookingItemResponse.builder()
                .id(item.getId())
                .inventoryId(item.getInventory().getId())
                .inventoryName(item.getInventory().getName())
                .quantity(item.getQuantity())
                .unitPrice(item.getUnitPrice())
                .subtotal(item.getSubtotal())
                .build();
    }

    public NotificationResponse toNotification(Notification n) {
        return NotificationResponse.builder()
                .id(n.getId())
                .notificationType(n.getNotificationType())
                .title(n.getTitle())
                .body(n.getBody())
                .referenceId(n.getReferenceId())
                .read(n.isRead())
                .createdAt(n.getCreatedAt())
                .build();
    }

    public MessageResponse toMessage(Message m) {
        return MessageResponse.builder()
                .id(m.getId())
                .senderId(m.getSenderId())
                .content(m.getContent())
                .readAt(m.getReadAt())
                .createdAt(m.getCreatedAt())
                .build();
    }
}
