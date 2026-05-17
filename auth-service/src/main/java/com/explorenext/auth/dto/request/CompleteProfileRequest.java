package com.explorenext.auth.dto.request;

import com.explorenext.auth.enums.Gender;
import com.explorenext.auth.enums.IdentityType;
import com.explorenext.auth.enums.TravelInterest;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Past;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.time.LocalDate;
import java.util.Set;

@Data
public class CompleteProfileRequest {

    @Past(message = "Date of birth must be in the past")
    private LocalDate dateOfBirth;

    private Gender gender;

    @Size(max = 100)
    private String nationality;

    @Pattern(regexp = "^[0-9]{10,15}$", message = "Invalid phone number format")
    private String phoneNumber;

    private String countryCode = "+91";

    @NotNull(message = "At least one travel interest is required")
    @Size(min = 1, message = "Select at least one travel interest")
    private Set<TravelInterest> interests;

    private IdentityType identityType;
    private String aadhaarNumber;
    private String passportNumber;
}
