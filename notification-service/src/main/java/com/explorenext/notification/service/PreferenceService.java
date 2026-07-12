package com.explorenext.notification.service;

import com.explorenext.notification.dto.request.UpdatePreferencesRequest;
import com.explorenext.notification.dto.response.NotificationPreferenceResponse;
import com.explorenext.notification.entity.NotificationPreference;
import com.explorenext.notification.enums.NotificationCategory;
import com.explorenext.notification.repository.NotificationPreferenceRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
@RequiredArgsConstructor
public class PreferenceService {
    private final NotificationPreferenceRepository repository;

    @Transactional
    public NotificationPreference getOrCreate(UUID userId) {
        return repository.findByUserIdAndDeletedFalse(userId)
                .orElseGet(() -> repository.save(NotificationPreference.builder()
                        .userId(userId)
                        .bookingUpdates(true)
                        .tripReminders(true)
                        .socialActivity(true)
                        .promotions(false)
                        .pushEnabled(true)
                        .emailProduct(true)
                        .build()));
    }

    @Transactional
    public NotificationPreferenceResponse getPreferences(UUID userId) {
        return toResponse(getOrCreate(userId));
    }

    @Transactional
    public NotificationPreferenceResponse updatePreferences(UUID userId, UpdatePreferencesRequest req) {
        NotificationPreference prefs = getOrCreate(userId);
        if (req.getBookingUpdates() != null) prefs.setBookingUpdates(req.getBookingUpdates());
        if (req.getTripReminders() != null) prefs.setTripReminders(req.getTripReminders());
        if (req.getSocialActivity() != null) prefs.setSocialActivity(req.getSocialActivity());
        if (req.getPromotions() != null) prefs.setPromotions(req.getPromotions());
        if (req.getPushEnabled() != null) prefs.setPushEnabled(req.getPushEnabled());
        if (req.getEmailProduct() != null) prefs.setEmailProduct(req.getEmailProduct());
        return toResponse(repository.save(prefs));
    }

    /**
     * Returns true when the notification should be persisted as an in-app row.
     */
    public boolean shouldPersistInApp(NotificationCategory category, NotificationPreference prefs) {
        return switch (category) {
            case SOCIAL -> prefs.isSocialActivity();
            case PROMOTIONS -> prefs.isPromotions();
            case BOOKING, PAYMENT, TRIP, SUBSCRIPTION, PARTNER, PLATFORM, SYSTEM -> true;
        };
    }

    /**
     * Returns true when a push should be attempted for this category given preferences.
     */
    public boolean shouldSendPush(NotificationCategory category, NotificationPreference prefs) {
        if (!prefs.isPushEnabled()) {
            return false;
        }
        return switch (category) {
            case BOOKING, PAYMENT -> prefs.isBookingUpdates();
            case TRIP -> prefs.isTripReminders();
            case SOCIAL -> prefs.isSocialActivity();
            case PROMOTIONS -> prefs.isPromotions();
            case SUBSCRIPTION, PARTNER, PLATFORM, SYSTEM -> true;
        };
    }

    /**
     * Product/marketing email gate. Security-critical account mail (OTP, password reset)
     * is sent outside this service and is never controlled by these preferences.
     * SYSTEM/PAYMENT/SUBSCRIPTION/PLATFORM product emails stay on; optional product
     * mail respects {@code emailProduct} (and category toggles for social/promos).
     */
    public boolean shouldSendEmail(NotificationCategory category, NotificationPreference prefs) {
        return switch (category) {
            case SYSTEM, PAYMENT, SUBSCRIPTION, PLATFORM -> true;
            case BOOKING, TRIP, PARTNER -> prefs.isEmailProduct();
            case SOCIAL -> prefs.isEmailProduct() && prefs.isSocialActivity();
            case PROMOTIONS -> prefs.isEmailProduct() && prefs.isPromotions();
        };
    }

    private NotificationPreferenceResponse toResponse(NotificationPreference p) {
        return NotificationPreferenceResponse.builder()
                .bookingUpdates(p.isBookingUpdates())
                .tripReminders(p.isTripReminders())
                .socialActivity(p.isSocialActivity())
                .promotions(p.isPromotions())
                .pushEnabled(p.isPushEnabled())
                .emailProduct(p.isEmailProduct())
                .build();
    }
}
