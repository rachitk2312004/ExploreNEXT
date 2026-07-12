package com.explorenext.trip.notification;

import com.explorenext.trip.entity.Trip;
import com.explorenext.trip.entity.TripMember;
import com.explorenext.trip.repository.TripMemberRepository;
import com.explorenext.trip.repository.TripRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TripReminderSchedulerTest {

    @Mock
    private TripRepository tripRepository;
    @Mock
    private TripMemberRepository tripMemberRepository;
    @Mock
    private NotificationPublisher notificationPublisher;

    private TripReminderScheduler scheduler;

    @BeforeEach
    void setUp() {
        scheduler = new TripReminderScheduler(tripRepository, tripMemberRepository, notificationPublisher);
    }

    @Test
    void enqueuesOwnerAndLinkedMembers_skipsUnlinked_dedupesOwnerInMembers() {
        UUID ownerId = UUID.randomUUID();
        UUID linked1 = UUID.randomUUID();
        UUID linked2 = UUID.randomUUID();
        UUID tripId = UUID.randomUUID();
        LocalDate tomorrow = LocalDate.now().plusDays(1);

        Trip trip = Trip.builder()
                .ownerUserId(ownerId)
                .title("Goa weekend")
                .destinationCity("Goa")
                .startDate(tomorrow)
                .endDate(tomorrow.plusDays(2))
                .build();
        trip.setId(tripId);

        when(tripRepository.findByStartDateAndDeletedFalse(tomorrow)).thenReturn(List.of(trip));
        when(tripMemberRepository.findByTripIdAndDeletedFalseOrderByCreatedAtAsc(tripId)).thenReturn(List.of(
                TripMember.builder().fullName("Linked One").linkedUserId(linked1).build(),
                TripMember.builder().fullName("No account").linkedUserId(null).build(),
                TripMember.builder().fullName("Linked Two").linkedUserId(linked2).build(),
                TripMember.builder().fullName("Owner as member").linkedUserId(ownerId).build()
        ));

        scheduler.sendUpcomingTripReminders();

        ArgumentCaptor<UUID> userIdCaptor = ArgumentCaptor.forClass(UUID.class);
        ArgumentCaptor<String> keyCaptor = ArgumentCaptor.forClass(String.class);
        verify(notificationPublisher, times(3)).publish(
                userIdCaptor.capture(),
                eq("TRIP"),
                eq("TRIP_UPCOMING"),
                anyString(),
                anyString(),
                eq(tripId.toString()),
                keyCaptor.capture());

        assertThat(userIdCaptor.getAllValues()).containsExactlyInAnyOrder(ownerId, linked1, linked2);
        assertThat(keyCaptor.getAllValues()).containsExactlyInAnyOrder(
                "trip:reminder:" + tripId + ":" + ownerId + ":" + tomorrow,
                "trip:reminder:" + tripId + ":" + linked1 + ":" + tomorrow,
                "trip:reminder:" + tripId + ":" + linked2 + ":" + tomorrow
        );
    }

    @Test
    void skipsTripWithNoOwnerAndNoLinkedMembers() {
        LocalDate tomorrow = LocalDate.now().plusDays(1);
        UUID tripId = UUID.randomUUID();
        Trip trip = Trip.builder()
                .ownerUserId(null)
                .destinationCity("Manali")
                .startDate(tomorrow)
                .endDate(tomorrow.plusDays(1))
                .build();
        trip.setId(tripId);

        when(tripRepository.findByStartDateAndDeletedFalse(tomorrow)).thenReturn(List.of(trip));
        when(tripMemberRepository.findByTripIdAndDeletedFalseOrderByCreatedAtAsc(tripId))
                .thenReturn(List.of(TripMember.builder().fullName("Guest").build()));

        scheduler.sendUpcomingTripReminders();

        verifyNoInteractions(notificationPublisher);
    }
}
