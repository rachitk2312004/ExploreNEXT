package com.explorenext.trip.dto.request;

import com.explorenext.trip.enums.IdProofType;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

import java.util.UUID;

@Data
public class AddTripMemberRequest {
    private UUID savedMemberId;
    /** Optional ExploreNEXT user id for this companion (used for trip reminders). */
    private UUID linkedUserId;
    @NotBlank
    private String fullName;
    private IdProofType idProofType;
    private String idNumber;
    private Integer age;
    private String gender;
}
