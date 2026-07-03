package com.explorenext.booking.security;

import com.explorenext.booking.entity.Partner;
import com.explorenext.booking.exception.BookingException;
import com.explorenext.booking.service.PartnerService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

import java.util.UUID;

@Component
@RequiredArgsConstructor
public class PartnerAccessService {
    private final PartnerService partnerService;

    public void requirePartnerRole() {
        if (!SecurityUtils.hasRole("PARTNER") && !SecurityUtils.hasRole("ADMIN")) {
            throw new BookingException("Partner access required", HttpStatus.FORBIDDEN);
        }
    }

    public Partner requirePartner(UUID userId) {
        requirePartnerRole();
        return partnerService.requirePartnerForInventory(userId);
    }

    public Partner requirePartner() {
        return requirePartner(SecurityUtils.currentUserId());
    }
}
