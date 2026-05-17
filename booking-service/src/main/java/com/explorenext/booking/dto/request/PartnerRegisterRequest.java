package com.explorenext.booking.dto.request;

import com.explorenext.booking.enums.PartnerType;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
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
    private String taxId;
}
