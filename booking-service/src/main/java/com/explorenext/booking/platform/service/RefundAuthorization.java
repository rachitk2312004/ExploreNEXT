package com.explorenext.booking.platform.service;

import com.explorenext.booking.entity.Partner;
import com.explorenext.booking.exception.BookingException;
import com.explorenext.booking.platform.spi.RefundSourceResolver;
import com.explorenext.booking.repository.PartnerRepository;
import com.explorenext.booking.security.SecurityUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

import java.util.UUID;

/**
 * Ownership rules for refund quotes and guest refund requests.
 * Guests: own booking only. Partners: own inventory only. Admins: all.
 */
@Component
@RequiredArgsConstructor
public class RefundAuthorization {

    private final PartnerRepository partnerRepository;

    public void assertCanAccessQuote(RefundSourceResolver.RefundQuote quote, UUID actorUserId) {
        if (quote == null) {
            throw new BookingException("Booking not found", HttpStatus.NOT_FOUND);
        }
        if (SecurityUtils.hasRole("ADMIN")) {
            return;
        }
        if (actorUserId != null && quote.userId() != null && quote.userId().equals(actorUserId)) {
            return;
        }
        if (SecurityUtils.hasRole("PARTNER") && quote.partnerId() != null && actorUserId != null) {
            Partner partner = partnerRepository.findByUserIdAndDeletedFalse(actorUserId).orElse(null);
            if (partner != null && quote.partnerId().equals(partner.getId())) {
                return;
            }
        }
        throw new BookingException("Not authorized for this booking", HttpStatus.FORBIDDEN);
    }
}
