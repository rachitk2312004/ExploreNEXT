package com.explorenext.booking.repository;

import com.explorenext.booking.entity.HostelBedAvailability;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public interface HostelBedAvailabilityRepository extends JpaRepository<HostelBedAvailability, UUID> {
    List<HostelBedAvailability> findByBedIdAndDateBetweenAndDeletedFalse(UUID bedId, LocalDate start, LocalDate end);
    List<HostelBedAvailability> findByBedIdInAndDateBetweenAndDeletedFalse(List<UUID> bedIds, LocalDate start, LocalDate end);
    boolean existsByBedIdAndDateAndDeletedFalse(UUID bedId, LocalDate date);
    List<HostelBedAvailability> findByBookingIdAndDeletedFalse(UUID bookingId);
}
