package com.explorenext.booking.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class ReviewReplyRequest {
    @NotBlank
    @Size(max = 2000)
    private String reply;
}
