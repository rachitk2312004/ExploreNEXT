package com.explorenext.booking.repository;

import com.explorenext.booking.entity.BusBookingSeat;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Set;
import java.util.UUID;

public interface BusBookingSeatRepository extends JpaRepository<BusBookingSeat, UUID> {
    List<BusBookingSeat> findByTripId(UUID tripId);

    List<BusBookingSeat> findByBooking_Id(UUID bookingId);

    @Query("SELECT s.seatNumber FROM BusBookingSeat s WHERE s.tripId = :tripId")
    Set<String> findBookedSeatNumbers(@Param("tripId") UUID tripId);

    void deleteByBooking_Id(UUID bookingId);
}
