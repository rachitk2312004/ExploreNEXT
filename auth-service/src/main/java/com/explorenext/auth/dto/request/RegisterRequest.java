package com.explorenext.auth.dto.request;

import com.explorenext.auth.enums.PartnerType;
import com.explorenext.auth.enums.RegistrationRole;
import com.explorenext.auth.validation.StrongPassword;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class RegisterRequest {

    @NotBlank(message = "Full name is required")
    @Size(max = 255)
    private String fullName;

    @NotBlank(message = "Email is required")
    @Email(message = "Invalid email format")
    private String email;

    @NotBlank(message = "Password is required")
    @StrongPassword
    private String password;

    @NotBlank(message = "Phone number is required")
    @Pattern(regexp = "^[0-9]{10,15}$", message = "Invalid phone number format")
    private String phoneNumber;

    private String countryCode = "+91";

    @NotNull(message = "Role selection is required")
    private RegistrationRole role;

    // Partner-specific fields
    private String businessName;
    private PartnerType businessType;
    private String licenseDetails;
    private String governmentId;
    private String businessAddress;
    private String contactNumber;
}
