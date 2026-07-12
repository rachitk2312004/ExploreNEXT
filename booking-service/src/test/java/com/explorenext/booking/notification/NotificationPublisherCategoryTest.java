package com.explorenext.booking.notification;

import com.explorenext.booking.enums.NotificationType;
import com.explorenext.booking.repository.NotificationRepository;
import com.explorenext.booking.repository.PartnerRepository;
import com.explorenext.booking.repository.PartnerSettingsRepository;
import com.explorenext.booking.service.BookingMapper;
import com.explorenext.booking.service.NotificationService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class NotificationPublisherCategoryTest {

    @Mock NotificationRepository notificationRepository;
    @Mock BookingMapper mapper;
    @Mock NotificationPublisher notificationPublisher;
    @Mock PartnerRepository partnerRepository;
    @Mock PartnerSettingsRepository partnerSettingsRepository;

    private NotificationService notificationService;

    @BeforeEach
    void setUp() {
        notificationService = new NotificationService(
                notificationRepository, mapper, notificationPublisher,
                partnerRepository, partnerSettingsRepository);
    }

    @Test
    void mapCategory_bookingPaymentPartnerAndPlatform() {
        assertEquals("BOOKING", NotificationPublisher.mapCategory(NotificationType.BOOKING_CONFIRMED));
        assertEquals("BOOKING", NotificationPublisher.mapCategory(NotificationType.NEW_BOOKING));
        assertEquals("BOOKING", NotificationPublisher.mapCategory(NotificationType.BOOKING_REMINDER));
        assertEquals("PAYMENT", NotificationPublisher.mapCategory(NotificationType.PAYMENT_SUCCESS));
        assertEquals("PAYMENT", NotificationPublisher.mapCategory(NotificationType.REFUND_COMPLETED));
        assertEquals("PARTNER", NotificationPublisher.mapCategory(NotificationType.PARTNER_APPROVED));
        assertEquals("PLATFORM", NotificationPublisher.mapCategory(NotificationType.NEW_MESSAGE));
        assertEquals("PLATFORM", NotificationPublisher.mapCategory(NotificationType.HOTEL_APPROVED));
        assertEquals("PLATFORM", NotificationPublisher.mapCategory(NotificationType.INVOICE_GENERATED));
        assertEquals("SYSTEM", NotificationPublisher.mapCategory(NotificationType.SYSTEM));
    }

    @Test
    void notify_enqueuesOutboxWithoutLocalPersist() {
        UUID userId = UUID.randomUUID();
        UUID refId = UUID.randomUUID();

        var result = notificationService.notify(userId, NotificationType.BOOKING_CONFIRMED,
                "Confirmed", "Your booking is confirmed", refId);

        assertNotNull(result);
        assertNull(result.getId());
        verify(notificationRepository, never()).save(org.mockito.ArgumentMatchers.any());
        ArgumentCaptor<String> keyCaptor = ArgumentCaptor.forClass(String.class);
        verify(notificationPublisher).publish(
                eq(userId),
                eq("BOOKING"),
                eq("BOOKING_CONFIRMED"),
                eq("Confirmed"),
                eq("Your booking is confirmed"),
                eq(refId.toString()),
                keyCaptor.capture());
        assertEquals("booking:BOOKING_CONFIRMED:" + userId + ":" + refId, keyCaptor.getValue());
    }

    @Test
    void notify_withoutReference_usesEpochSuffixInIdempotencyKey() {
        UUID userId = UUID.randomUUID();

        notificationService.notify(userId, NotificationType.SYSTEM, "Hello", "World", null);

        ArgumentCaptor<String> keyCaptor = ArgumentCaptor.forClass(String.class);
        verify(notificationPublisher).publish(
                eq(userId),
                eq("SYSTEM"),
                eq("SYSTEM"),
                eq("Hello"),
                eq("World"),
                isNull(),
                keyCaptor.capture());
        assertTrue(keyCaptor.getValue().startsWith("booking:SYSTEM:" + userId + ":none:"));
    }
}
