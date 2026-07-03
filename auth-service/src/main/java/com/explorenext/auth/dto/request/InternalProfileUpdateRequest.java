package com.explorenext.auth.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class InternalProfileUpdateRequest {
    @NotBlank
    @Size(max = 255)
    private String fullName;
}
