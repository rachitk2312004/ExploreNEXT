package com.explorenext.booking.notification;

import com.explorenext.booking.entity.Partner;
import com.explorenext.booking.entity.PartnerSettings;
import com.explorenext.booking.enums.NotificationType;
import com.explorenext.booking.repository.NotificationRepository;
import com.explorenext.booking.repository.PartnerRepository;
import com.explorenext.booking.repository.PartnerSettingsRepository;
import com.explorenext.booking.service.BookingMapper;
import com.explorenext.booking.service.NotificationService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PartnerNotificationPreferenceTest {

    @Mock NotificationRepository notificationRepository;
    @Mock BookingMapper mapper;
    @Mock NotificationPublisher notificationPublisher;
    @Mock PartnerRepository partnerRepository;
    @Mock PartnerSettingsRepository partnerSettingsRepository;

    private NotificationService notificationService;
    private UUID partnerUserId;
    private UUID partnerId;

    @BeforeEach
    void setUp() {
        notificationService = new NotificationService(
                notificationRepository, mapper, notificationPublisher,
                partnerRepository, partnerSettingsRepository);
        partnerUserId = UUID.randomUUID();
        partnerId = UUID.randomUUID();
        Partner partner = Partner.builder().userId(partnerUserId).build();
        partner.setId(partnerId);
        lenient().when(partnerRepository.findByUserIdAndDeletedFalse(partnerUserId)).thenReturn(Optional.of(partner));
    }

    @Test
    void notifyBookingsFalse_skipsNewBooking() {
        PartnerSettings settings = PartnerSettings.builder()
                .notifyBookings(false)
                .notifyReviews(true)
                .notifyPayouts(true)
                .build();
        when(partnerSettingsRepository.findByPartnerIdAndDeletedFalse(partnerId))
                .thenReturn(Optional.of(settings));

        var result = notificationService.notify(
                partnerUserId, NotificationType.NEW_BOOKING, "New booking", "body", UUID.randomUUID());

        assertThat(result).isNull();
        verify(notificationPublisher, never()).publish(any(), anyString(), anyString(), anyString(), anyString(), any(), anyString());
        verify(notificationRepository, never()).save(any());
    }

    @Test
    void notifyReviewsFalse_skipsReviewReceived() {
        PartnerSettings settings = PartnerSettings.builder()
                .notifyBookings(true)
                .notifyReviews(false)
                .notifyPayouts(true)
                .build();
        when(partnerSettingsRepository.findByPartnerIdAndDeletedFalse(partnerId))
                .thenReturn(Optional.of(settings));

        var result = notificationService.notify(
                partnerUserId, NotificationType.REVIEW_RECEIVED, "Review", "body", UUID.randomUUID());

        assertThat(result).isNull();
        verify(notificationPublisher, never()).publish(any(), anyString(), anyString(), anyString(), anyString(), any(), anyString());
    }

    @Test
    void notifyPayoutsFalse_skipsWithdrawalApproved() {
        PartnerSettings settings = PartnerSettings.builder()
                .notifyBookings(true)
                .notifyReviews(true)
                .notifyPayouts(false)
                .build();
        when(partnerSettingsRepository.findByPartnerIdAndDeletedFalse(partnerId))
                .thenReturn(Optional.of(settings));

        var result = notificationService.notify(
                partnerUserId, NotificationType.WITHDRAWAL_APPROVED, "Payout", "body", UUID.randomUUID());

        assertThat(result).isNull();
        verify(notificationPublisher, never()).publish(any(), anyString(), anyString(), anyString(), anyString(), any(), anyString());
    }

    @Test
    void partnerApproved_stillEnqueuesWhenBookingsDisabled() {
        var result = notificationService.notify(
                partnerUserId, NotificationType.PARTNER_APPROVED, "Approved", "body", partnerId);

        assertThat(result).isNotNull();
        verify(notificationPublisher).publish(
                eq(partnerUserId),
                eq("PARTNER"),
                eq("PARTNER_APPROVED"),
                eq("Approved"),
                eq("body"),
                eq(partnerId.toString()),
                anyString());
        verify(notificationRepository, never()).save(any());
        verify(partnerSettingsRepository, never()).findByPartnerIdAndDeletedFalse(any());
    }
}
