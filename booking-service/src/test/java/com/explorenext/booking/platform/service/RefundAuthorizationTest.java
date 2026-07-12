package com.explorenext.booking.platform.service;

import com.explorenext.booking.entity.Partner;
import com.explorenext.booking.exception.BookingException;
import com.explorenext.booking.platform.spi.RefundSourceResolver;
import com.explorenext.booking.repository.PartnerRepository;
import com.explorenext.booking.security.SecurityUtils;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RefundAuthorizationTest {

    @Mock PartnerRepository partnerRepository;
    @InjectMocks RefundAuthorization authorization;

    @AfterEach
    void clear() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void guestOwnsBooking() {
        UUID owner = UUID.randomUUID();
        authenticate(owner, "USER");
        assertThatCode(() -> authorization.assertCanAccessQuote(quote(owner, UUID.randomUUID()), owner))
                .doesNotThrowAnyException();
    }

    @Test
    void guestCannotPreviewOthersBooking() {
        UUID owner = UUID.randomUUID();
        UUID stranger = UUID.randomUUID();
        authenticate(stranger, "USER");
        assertThatThrownBy(() -> authorization.assertCanAccessQuote(quote(owner, UUID.randomUUID()), stranger))
                .isInstanceOf(BookingException.class)
                .extracting(ex -> ((BookingException) ex).getStatus())
                .isEqualTo(HttpStatus.FORBIDDEN);
    }

    @Test
    void partnerOnlyOwnsOwnInventory() {
        UUID partnerUser = UUID.randomUUID();
        UUID partnerId = UUID.randomUUID();
        UUID otherPartnerId = UUID.randomUUID();
        authenticate(partnerUser, "PARTNER");
        Partner partner = Partner.builder().build();
        partner.setId(partnerId);
        when(partnerRepository.findByUserIdAndDeletedFalse(partnerUser)).thenReturn(Optional.of(partner));

        assertThatCode(() -> authorization.assertCanAccessQuote(
                quote(UUID.randomUUID(), partnerId), partnerUser)).doesNotThrowAnyException();

        assertThatThrownBy(() -> authorization.assertCanAccessQuote(
                quote(UUID.randomUUID(), otherPartnerId), partnerUser))
                .isInstanceOf(BookingException.class);
    }

    @Test
    void adminCanAccessAny() {
        UUID admin = UUID.randomUUID();
        authenticate(admin, "ADMIN");
        assertThatCode(() -> authorization.assertCanAccessQuote(
                quote(UUID.randomUUID(), UUID.randomUUID()), admin)).doesNotThrowAnyException();
    }

    private RefundSourceResolver.RefundQuote quote(UUID userId, UUID partnerId) {
        return new RefundSourceResolver.RefundQuote(
                UUID.randomUUID(), userId, partnerId, "INR",
                BigDecimal.TEN, BigDecimal.TEN, "note");
    }

    private void authenticate(UUID userId, String role) {
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(
                        new SecurityUtils.AuthUser(userId, List.of(role)),
                        null,
                        List.of(new SimpleGrantedAuthority("ROLE_" + role))));
    }
}
