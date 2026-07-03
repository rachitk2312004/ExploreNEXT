package com.explorenext.booking.dto.request;

import com.explorenext.booking.enums.SeatClass;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.*;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SeatDefinitionRequest {
    @NotBlank @Size(max = 16)
    private String number;
    private int row;
    private int col;
    private SeatClass seatClass;
    private boolean window;
    private boolean ladies;
    private boolean reserved;
}
