package com.explorenext.trip.notification;

import com.explorenext.trip.entity.Trip;
import com.explorenext.trip.entity.TripMember;
import com.explorenext.trip.repository.TripMemberRepository;
import com.explorenext.trip.repository.TripRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Daily reminders for trips starting tomorrow.
 * Recipients: trip owner plus members with a non-null {@code linkedUserId}.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class TripReminderScheduler {

    private final TripRepository tripRepository;
    private final TripMemberRepository tripMemberRepository;
    private final NotificationPublisher notificationPublisher;

    @Scheduled(cron = "${app.trip-reminder-cron:0 0 9 * * *}")
    @Transactional
    public void sendUpcomingTripReminders() {
        LocalDate tomorrow = LocalDate.now().plusDays(1);
        List<Trip> trips = tripRepository.findByStartDateAndDeletedFalse(tomorrow);
        log.info("trip_reminder_scheduler date={} candidates={}", tomorrow, trips.size());

        for (Trip trip : trips) {
            Set<UUID> recipients = collectRecipients(trip);
            if (recipients.isEmpty()) {
                continue;
            }

            String title = "Trip coming up";
            String destination = trip.getDestinationCity() != null ? trip.getDestinationCity() : "your destination";
            String tripTitle = trip.getTitle() != null && !trip.getTitle().isBlank()
                    ? trip.getTitle()
                    : "Your trip";
            String body = tripTitle + " to " + destination + " starts tomorrow (" + trip.getStartDate() + ").";
            String referenceId = trip.getId().toString();

            for (UUID userId : recipients) {
                String idempotencyKey = "trip:reminder:" + trip.getId() + ":"
                        + userId + ":" + trip.getStartDate();
                notificationPublisher.publish(
                        userId,
                        "TRIP",
                        "TRIP_UPCOMING",
                        title,
                        body,
                        referenceId,
                        idempotencyKey);
            }
        }
    }

    private Set<UUID> collectRecipients(Trip trip) {
        Set<UUID> recipients = new LinkedHashSet<>();
        if (trip.getOwnerUserId() != null) {
            recipients.add(trip.getOwnerUserId());
        }
        List<TripMember> members = tripMemberRepository
                .findByTripIdAndDeletedFalseOrderByCreatedAtAsc(trip.getId());
        for (TripMember member : members) {
            if (member.getLinkedUserId() != null) {
                recipients.add(member.getLinkedUserId());
            }
        }
        return recipients;
    }
}
