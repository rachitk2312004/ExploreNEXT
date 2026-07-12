package com.explorenext.booking.service;

import com.explorenext.booking.dto.response.*;
import com.explorenext.booking.entity.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
@RequiredArgsConstructor
public class BookingMapper {

    private final AuthInternalClient authInternalClient;

    public PartnerResponse toPartnerResponse(Partner p) {
        return PartnerResponse.builder()
                .id(p.getId())
                .userId(p.getUserId())
                .businessName(p.getBusinessName())
                .partnerType(p.getPartnerType())
                .status(p.getStatus())
                .contactEmail(p.getContactEmail())
                .contactPhone(p.getContactPhone())
                .addressLine1(p.getAddressLine1())
                .city(p.getCity())
                .state(p.getState())
                .country(p.getCountry())
                .postalCode(p.getPostalCode())
                .taxId(p.getTaxId())
                .panNumber(p.getPanNumber())
                .description(p.getDescription())
                .website(p.getWebsite())
                .latitude(p.getLatitude())
                .longitude(p.getLongitude())
                .mapsLink(p.getMapsLink())
                .rejectionReason(p.getRejectionReason())
                .termsAcceptedAt(p.getTermsAcceptedAt())
                .submittedAt(p.getSubmittedAt())
                .approvedAt(p.getApprovedAt())
                .createdAt(p.getCreatedAt())
                .canPublish(p.getStatus() == com.explorenext.booking.enums.PartnerStatus.APPROVED)
                .build();
    }

    public PartnerStatusHistoryResponse toStatusHistory(PartnerStatusHistory h) {
        return PartnerStatusHistoryResponse.builder()
                .id(h.getId())
                .fromStatus(h.getFromStatus())
                .toStatus(h.getToStatus())
                .note(h.getNote())
                .actorRole(h.getActorRole())
                .createdAt(h.getCreatedAt())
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
                .rules(i.getRules())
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
        AuthInternalClient.UserSummary summary = authInternalClient.getUserSummary(b.getUserId());
        String guestName = summary != null && summary.fullName() != null && !summary.fullName().isBlank()
                ? summary.fullName()
                : "Traveler " + b.getUserId().toString().substring(0, 8);
        String guestEmail = summary != null ? summary.email() : null;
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
                .checkedInAt(b.getCheckedInAt())
                .checkedOutAt(b.getCheckedOutAt())
                .guestUserId(b.getUserId())
                .guestName(guestName)
                .guestEmail(guestEmail)
                .items(items)
                .build();
    }

    public BookingResponse toPartnerBooking(Booking b) {
        return toBooking(b);
    }

    public PartnerReviewResponse toReview(Review r) {
        String guestName = r.getGuestName() != null ? r.getGuestName()
                : "Traveler " + r.getUserId().toString().substring(0, 8);
        return PartnerReviewResponse.builder()
                .id(r.getId())
                .inventoryId(r.getInventory().getId())
                .listingName(r.getInventory().getName())
                .guestUserId(r.getUserId())
                .guestName(guestName)
                .guestEmail(r.getGuestEmail())
                .rating(r.getRating())
                .title(r.getTitle())
                .comment(r.getComment())
                .partnerReply(r.getPartnerReply())
                .partnerRepliedAt(r.getPartnerRepliedAt())
                .createdAt(r.getCreatedAt())
                .build();
    }

    public SupportTicketResponse toSupportTicket(SupportTicket t) {
        return SupportTicketResponse.builder()
                .id(t.getId())
                .subject(t.getSubject())
                .category(t.getCategory())
                .priority(t.getPriority())
                .status(t.getStatus())
                .messages(t.getMessages().stream().filter(m -> !m.isDeleted()).map(this::toSupportMessage).toList())
                .attachments(t.getAttachments().stream().filter(a -> !a.isDeleted()).map(this::toSupportAttachment).toList())
                .createdAt(t.getCreatedAt())
                .updatedAt(t.getUpdatedAt())
                .build();
    }

    public SupportMessageResponse toSupportMessage(SupportMessage m) {
        return SupportMessageResponse.builder()
                .id(m.getId())
                .senderId(m.getSenderId())
                .content(m.getContent())
                .createdAt(m.getCreatedAt())
                .build();
    }

    public SupportAttachmentResponse toSupportAttachment(SupportAttachment a) {
        return SupportAttachmentResponse.builder()
                .id(a.getId())
                .fileUrl(a.getFileUrl())
                .fileName(a.getFileName())
                .contentType(a.getContentType())
                .build();
    }

    public PlaceSuggestionResponse toPlaceSuggestion(PlaceSuggestion p) {
        List<String> images = p.getImageUrls() != null && !p.getImageUrls().isBlank()
                ? List.of(p.getImageUrls().split(",")) : List.of();
        return PlaceSuggestionResponse.builder()
                .id(p.getId())
                .name(p.getName())
                .address(p.getAddress())
                .city(p.getCity())
                .state(p.getState())
                .description(p.getDescription())
                .estimatedPrice(p.getEstimatedPrice())
                .contactNumber(p.getContactNumber())
                .images(images)
                .status(p.getStatus())
                .createdAt(p.getCreatedAt())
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
