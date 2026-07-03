package com.explorenext.booking.dto.response;

import com.explorenext.booking.enums.SeatClass;
import lombok.*;

@Data @Builder @NoArgsConstructor @AllArgsConstructor
public class SeatDefinitionResponse {
    private String number;
    private int row;
    private int col;
    private SeatClass seatClass;
    private boolean window;
    private boolean ladies;
    private boolean reserved;
    private boolean booked;
}
