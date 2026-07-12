package com.explorenext.notification;

import com.explorenext.notification.dto.request.IngestNotificationRequest;
import com.explorenext.notification.dto.request.UpdatePreferencesRequest;
import com.explorenext.notification.enums.DeliveryStatus;
import com.explorenext.notification.enums.NotificationCategory;
import com.explorenext.notification.enums.NotificationType;
import com.explorenext.notification.push.ExpoPushClient;
import com.explorenext.notification.repository.NotificationRepository;
import com.explorenext.notification.service.NotificationService;
import com.explorenext.notification.service.PreferenceService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.test.context.ActiveProfiles;

import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("test")
class PreferenceFilteringTest {

    @Autowired NotificationService notificationService;
    @Autowired PreferenceService preferenceService;
    @Autowired NotificationRepository notificationRepository;
    @MockBean ExpoPushClient expoPushClient;

    private UpdatePreferencesRequest allOn() {
        UpdatePreferencesRequest prefs = new UpdatePreferencesRequest();
        prefs.setBookingUpdates(true);
        prefs.setTripReminders(true);
        prefs.setSocialActivity(true);
        prefs.setPromotions(true);
        prefs.setPushEnabled(true);
        prefs.setEmailProduct(true);
        return prefs;
    }

    @Test
    void socialDisabled_skipsEntirely() {
        UUID userId = UUID.randomUUID();
        UpdatePreferencesRequest prefs = allOn();
        prefs.setSocialActivity(false);
        preferenceService.updatePreferences(userId, prefs);

        IngestNotificationRequest req = new IngestNotificationRequest();
        req.setUserId(userId);
        req.setCategory(NotificationCategory.SOCIAL);
        req.setType(NotificationType.LIKE);
        req.setTitle("Someone liked your post");
        req.setIdempotencyKey("social-" + UUID.randomUUID());
        req.setSourceService("social-service");

        Optional<?> result = notificationService.ingest(req);
        assertTrue(result.isEmpty());
        assertTrue(notificationRepository.findAll().stream()
                .noneMatch(n -> n.getUserId().equals(userId)));
    }

    @Test
    void promotionsDisabled_skipsEntirely() {
        UUID userId = UUID.randomUUID();
        preferenceService.getOrCreate(userId);

        IngestNotificationRequest req = new IngestNotificationRequest();
        req.setUserId(userId);
        req.setCategory(NotificationCategory.PROMOTIONS);
        req.setType(NotificationType.SYSTEM);
        req.setTitle("Promo");
        req.setIdempotencyKey("promo-" + UUID.randomUUID());
        req.setSourceService("platform");

        assertTrue(notificationService.ingest(req).isEmpty());
    }

    @Test
    void pushDisabled_persistsInboxWithoutPush() {
        UUID userId = UUID.randomUUID();
        UpdatePreferencesRequest prefs = allOn();
        prefs.setPushEnabled(false);
        preferenceService.updatePreferences(userId, prefs);

        IngestNotificationRequest req = new IngestNotificationRequest();
        req.setUserId(userId);
        req.setCategory(NotificationCategory.BOOKING);
        req.setType(NotificationType.BOOKING_CONFIRMED);
        req.setTitle("Booking confirmed");
        req.setIdempotencyKey("booking-" + UUID.randomUUID());
        req.setSourceService("booking-service");

        var result = notificationService.ingest(req);
        assertTrue(result.isPresent());
        var row = notificationRepository.findAll().stream()
                .filter(n -> n.getUserId().equals(userId))
                .findFirst()
                .orElseThrow();
        assertEquals(DeliveryStatus.SKIPPED, row.getDeliveryStatus());
    }

    @Test
    void bookingUpdatesOff_skipsPushButKeepsInbox() {
        UUID userId = UUID.randomUUID();
        UpdatePreferencesRequest prefs = allOn();
        prefs.setBookingUpdates(false);
        preferenceService.updatePreferences(userId, prefs);

        IngestNotificationRequest req = new IngestNotificationRequest();
        req.setUserId(userId);
        req.setCategory(NotificationCategory.PAYMENT);
        req.setType(NotificationType.PAYMENT_SUCCESS);
        req.setTitle("Payment received");
        req.setIdempotencyKey("pay-" + UUID.randomUUID());
        req.setSourceService("booking-service");

        assertTrue(notificationService.ingest(req).isPresent());
        var row = notificationRepository.findAll().stream()
                .filter(n -> n.getUserId().equals(userId))
                .findFirst()
                .orElseThrow();
        assertEquals(DeliveryStatus.SKIPPED, row.getDeliveryStatus());
    }

    @Test
    void preferencesAreScopedPerUser_noCrossUserBleed() {
        UUID a = UUID.randomUUID();
        UUID b = UUID.randomUUID();
        UpdatePreferencesRequest prefsA = allOn();
        prefsA.setPromotions(true);
        preferenceService.updatePreferences(a, prefsA);
        preferenceService.getOrCreate(b);

        assertTrue(preferenceService.getPreferences(a).isPromotions());
        assertFalse(preferenceService.getPreferences(b).isPromotions());
    }

    @Test
    void emailProduct_gatesOptionalCategoriesOnly() {
        UUID userId = UUID.randomUUID();
        UpdatePreferencesRequest prefs = allOn();
        prefs.setEmailProduct(false);
        var saved = preferenceService.updatePreferences(userId, prefs);
        var entity = preferenceService.getOrCreate(userId);

        assertFalse(saved.isEmailProduct());
        assertTrue(preferenceService.shouldSendEmail(NotificationCategory.SYSTEM, entity));
        assertFalse(preferenceService.shouldSendEmail(NotificationCategory.BOOKING, entity));
        assertFalse(preferenceService.shouldSendEmail(NotificationCategory.PROMOTIONS, entity));
    }
}
