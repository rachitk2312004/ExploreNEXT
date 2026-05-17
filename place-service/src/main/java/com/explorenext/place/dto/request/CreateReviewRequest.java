package com.explorenext.place.dto.request;

import jakarta.validation.constraints.*;
import lombok.Data;

@Data
public class CreateReviewRequest {
    @Min(1) @Max(5) private int rating;
    private String title;
    @NotBlank private String content;
}
