package com.explorenext.trip.dto.request;

import com.explorenext.trip.enums.IdProofType;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

import java.util.UUID;

@Data
public class AddTripMemberRequest {
    private UUID savedMemberId;
    @NotBlank
    private String fullName;
    private IdProofType idProofType;
    private String idNumber;
    private Integer age;
    private String gender;
}
