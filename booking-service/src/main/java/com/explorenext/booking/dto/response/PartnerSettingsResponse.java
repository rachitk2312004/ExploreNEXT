package com.explorenext.booking.dto.response;

import lombok.Builder;
import lombok.Data;

import java.time.Instant;

@Data
@Builder
public class PartnerSettingsResponse {
    private String fullName;
    private String email;
    private String businessName;
    private String gstNumber;
    private String bankAccountName;
    private String bankAccountNumber;
    private String bankIfsc;
    private String bankName;
    private String upiId;
    private String contactEmail;
    private String contactPhone;
    private String profileImageUrl;
    private boolean notifyBookings;
    private boolean notifyReviews;
    private boolean notifyPayouts;
    private boolean notifyMarketing;
    private Instant updatedAt;
}
