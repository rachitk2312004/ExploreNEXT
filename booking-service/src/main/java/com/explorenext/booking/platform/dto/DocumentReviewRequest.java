package com.explorenext.booking.platform.dto;

import jakarta.validation.constraints.Size;
import lombok.*;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class DocumentReviewRequest {
    @Size(max = 2000)
    private String note;
}
