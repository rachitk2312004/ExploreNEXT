package com.explorenext.auth.dto.request;

import com.explorenext.auth.enums.Gender;
import com.explorenext.auth.enums.TravelInterest;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.time.LocalDate;
import java.util.Set;

@Data
public class UpdateProfileRequest {

    @Size(max = 255)
    private String fullName;

    private LocalDate dateOfBirth;
    private Gender gender;

    @Size(max = 100)
    private String nationality;

    private Set<TravelInterest> interests;
}
