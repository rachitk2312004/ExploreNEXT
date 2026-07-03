package com.explorenext.booking.repository;

import com.explorenext.booking.entity.BookingItem;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public interface BookingItemRepository extends JpaRepository<BookingItem, UUID> {
    List<BookingItem> findByBookingIdAndDeletedFalse(UUID bookingId);

    @Query("""
            SELECT bi.inventory.id, bi.inventory.name, COUNT(bi), COALESCE(SUM(bi.subtotal), 0)
            FROM BookingItem bi
            JOIN bi.booking b
            WHERE bi.deleted = false AND b.deleted = false
            AND b.status IN ('CONFIRMED', 'CHECKED_IN', 'CHECKED_OUT', 'COMPLETED')
            AND bi.inventory.partner.id = :partnerId
            AND b.createdAt BETWEEN :from AND :to
            GROUP BY bi.inventory.id, bi.inventory.name
            ORDER BY COUNT(bi) DESC
            """)
    List<Object[]> popularListings(@Param("partnerId") UUID partnerId,
                                   @Param("from") Instant from,
                                   @Param("to") Instant to);

    @Query("""
            SELECT bi.inventory.name, COALESCE(SUM(bi.subtotal), 0)
            FROM BookingItem bi
            JOIN bi.booking b
            WHERE bi.deleted = false AND b.deleted = false
            AND b.status IN ('CONFIRMED', 'CHECKED_IN', 'CHECKED_OUT', 'COMPLETED')
            AND bi.inventory.partner.id = :partnerId
            AND b.createdAt BETWEEN :from AND :to
            GROUP BY bi.inventory.id, bi.inventory.name
            """)
    List<Object[]> revenueByListing(@Param("partnerId") UUID partnerId,
                                    @Param("from") Instant from,
                                    @Param("to") Instant to);
}
