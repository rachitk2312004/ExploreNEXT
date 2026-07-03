package com.explorenext.booking.dto.request;

import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class UpdatePartnerSettingsRequest {
    @Size(max = 255)
    private String businessName;
    @Size(max = 50)
    private String gstNumber;
    @Size(max = 255)
    private String bankAccountName;
    @Size(max = 50)
    private String bankAccountNumber;
    @Size(max = 20)
    private String bankIfsc;
    @Size(max = 255)
    private String bankName;
    @Size(max = 100)
    private String upiId;
    @Size(max = 255)
    private String contactEmail;
    @Size(max = 20)
    private String contactPhone;
    private Boolean notifyBookings;
    private Boolean notifyReviews;
    private Boolean notifyPayouts;
    private Boolean notifyMarketing;
    @Size(max = 255)
    private String fullName;
    private String currentPassword;
    @Size(min = 8, max = 128)
    private String newPassword;
}
