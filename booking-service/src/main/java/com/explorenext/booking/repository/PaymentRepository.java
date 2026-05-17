package com.explorenext.booking.repository;

import com.explorenext.booking.entity.Payment;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface PaymentRepository extends JpaRepository<Payment, UUID> {
    List<Payment> findByBookingIdAndDeletedFalse(UUID bookingId);
}
