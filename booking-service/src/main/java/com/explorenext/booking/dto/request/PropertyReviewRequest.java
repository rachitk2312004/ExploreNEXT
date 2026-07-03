package com.explorenext.booking.dto.request;

import jakarta.validation.constraints.*;
import lombok.*;

import java.util.List;

/** Guest review submission/edit for a property. Sub-ratings are optional. */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PropertyReviewRequest {
    @Min(1) @Max(5)
    private int rating;

    @Min(1) @Max(5) private Integer cleanliness;
    @Min(1) @Max(5) private Integer location;
    @Min(1) @Max(5) private Integer staff;
    @Min(1) @Max(5) private Integer facilities;
    @Min(1) @Max(5) private Integer value;

    @Size(max = 4000)
    private String comment;

    private List<String> photos;
}
