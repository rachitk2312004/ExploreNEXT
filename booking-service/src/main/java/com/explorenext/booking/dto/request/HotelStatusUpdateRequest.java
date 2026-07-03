package com.explorenext.booking.dto.request;

import com.explorenext.booking.enums.PropertyStatus;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.*;

/** Status transition for a hotel (partner submit/unpublish, admin moderation). */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class HotelStatusUpdateRequest {
    @NotNull
    private PropertyStatus status;
    @Size(max = 2000)
    private String note;
}
