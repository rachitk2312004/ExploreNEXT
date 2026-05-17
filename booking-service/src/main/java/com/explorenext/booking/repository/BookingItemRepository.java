package com.explorenext.booking.repository;

import com.explorenext.booking.entity.BookingItem;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface BookingItemRepository extends JpaRepository<BookingItem, UUID> {
    List<BookingItem> findByBookingIdAndDeletedFalse(UUID bookingId);
}
