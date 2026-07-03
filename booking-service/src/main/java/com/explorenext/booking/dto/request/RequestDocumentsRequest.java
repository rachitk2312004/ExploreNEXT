package com.explorenext.booking.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

/** Admin asks a partner to supply additional/corrected documents during review. */
@Data
public class RequestDocumentsRequest {
    @NotBlank
    @Size(max = 2000)
    private String note;
}
