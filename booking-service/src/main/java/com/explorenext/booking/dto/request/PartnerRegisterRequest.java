package com.explorenext.booking.dto.request;

import com.explorenext.booking.enums.PartnerType;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class PartnerRegisterRequest {
    @NotBlank
    private String businessName;
    @NotNull
    private PartnerType partnerType;
    @NotBlank
    @Email
    private String contactEmail;
    private String contactPhone;
    private String addressLine1;
    private String city;
    private String state;
    private String country;
    private String postalCode;
    /** GST / tax identifier. */
    private String taxId;
    private String panNumber;
    @Size(max = 4000)
    private String description;
    private String website;
    private Double latitude;
    private Double longitude;
    private String mapsLink;

    /** Must be true — the partner has to accept the platform terms before submitting. */
    private boolean termsAccepted;

    @AssertTrue(message = "You must accept the partner terms to submit")
    public boolean isTermsAccepted() {
        return termsAccepted;
    }
}
