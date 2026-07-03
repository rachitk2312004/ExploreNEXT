package com.explorenext.booking.dto.request;

import com.explorenext.booking.enums.SeatClass;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.*;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SeatSelectionRequest {
    @NotBlank @Size(max = 16)
    private String seatNumber;
    private SeatClass seatClass;
    @Size(max = 255)
    private String passengerName;
}
