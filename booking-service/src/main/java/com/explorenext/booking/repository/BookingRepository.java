package com.explorenext.booking.repository;

import com.explorenext.booking.entity.Booking;
import com.explorenext.booking.enums.BookingStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

public interface BookingRepository extends JpaRepository<Booking, UUID> {
    Optional<Booking> findByIdAndDeletedFalse(UUID id);
    Page<Booking> findByUserIdAndDeletedFalseOrderByCreatedAtDesc(UUID userId, Pageable pageable);
    Page<Booking> findByUserIdAndStatusAndDeletedFalse(UUID userId, BookingStatus status, Pageable pageable);

    @Query("SELECT COALESCE(SUM(b.totalAmount), 0) FROM Booking b WHERE b.deleted = false AND b.status = :status AND b.confirmedAt BETWEEN :from AND :to")
    BigDecimal sumRevenue(@Param("status") BookingStatus status, @Param("from") Instant from, @Param("to") Instant to);

    @Query("SELECT COUNT(b) FROM Booking b WHERE b.deleted = false AND b.status = :status AND b.createdAt BETWEEN :from AND :to")
    long countByStatusAndPeriod(@Param("status") BookingStatus status, @Param("from") Instant from, @Param("to") Instant to);

    /** Partner-scoped revenue: only bookings that include an inventory owned by the given partner. */
    @Query("""
            SELECT COALESCE(SUM(b.totalAmount), 0) FROM Booking b
            JOIN b.items bi
            WHERE b.deleted = false AND b.status = :status
            AND b.confirmedAt BETWEEN :from AND :to
            AND bi.inventory.partner.id = :partnerId
            """)
    BigDecimal sumRevenueByPartner(@Param("status") BookingStatus status,
                                   @Param("from") Instant from,
                                   @Param("to") Instant to,
                                   @Param("partnerId") UUID partnerId);

    /** Partner-scoped booking count (distinct bookings touching this partner's inventory). */
    @Query("""
            SELECT COUNT(DISTINCT b) FROM Booking b
            JOIN b.items bi
            WHERE b.deleted = false AND b.status = :status
            AND b.createdAt BETWEEN :from AND :to
            AND bi.inventory.partner.id = :partnerId
            """)
    long countByStatusAndPeriodAndPartner(@Param("status") BookingStatus status,
                                          @Param("from") Instant from,
                                          @Param("to") Instant to,
                                          @Param("partnerId") UUID partnerId);

    @Query("""
            SELECT DISTINCT b FROM Booking b
            JOIN b.items bi
            WHERE b.deleted = false AND bi.inventory.partner.id = :partnerId
            AND (:status IS NULL OR b.status = :status)
            AND (:search IS NULL OR LOWER(bi.inventory.name) LIKE LOWER(CONCAT('%', :search, '%')))
            """)
    Page<Booking> findByPartner(@Param("partnerId") UUID partnerId,
                                @Param("status") BookingStatus status,
                                @Param("search") String search,
                                Pageable pageable);

    @Query("""
            SELECT DISTINCT b FROM Booking b
            JOIN b.items bi
            WHERE b.deleted = false AND b.id = :bookingId AND bi.inventory.partner.id = :partnerId
            """)
    Optional<Booking> findByIdAndPartnerId(@Param("bookingId") UUID bookingId,
                                           @Param("partnerId") UUID partnerId);

    @Query("""
            SELECT COUNT(DISTINCT b) FROM Booking b
            JOIN b.items bi
            WHERE b.deleted = false AND bi.inventory.partner.id = :partnerId
            """)
    long countByPartner(@Param("partnerId") UUID partnerId);

    @Query("""
            SELECT COUNT(DISTINCT b) FROM Booking b
            JOIN b.items bi
            WHERE b.deleted = false AND bi.inventory.partner.id = :partnerId
            AND b.status = :status
            """)
    long countByPartnerAndStatus(@Param("partnerId") UUID partnerId, @Param("status") BookingStatus status);

    @Query("""
            SELECT DISTINCT b FROM Booking b
            JOIN b.items bi
            WHERE b.deleted = false AND bi.inventory.partner.id = :partnerId
            ORDER BY b.createdAt DESC
            """)
    Page<Booking> findRecentByPartner(@Param("partnerId") UUID partnerId, Pageable pageable);

    @Query("""
            SELECT COALESCE(AVG(b.totalAmount), 0) FROM Booking b
            JOIN b.items bi
            WHERE b.deleted = false AND b.status IN ('CONFIRMED', 'CHECKED_IN', 'CHECKED_OUT', 'COMPLETED')
            AND bi.inventory.partner.id = :partnerId
            AND b.createdAt BETWEEN :from AND :to
            """)
    BigDecimal avgBookingValueByPartner(@Param("partnerId") UUID partnerId,
                                        @Param("from") Instant from,
                                        @Param("to") Instant to);
}
