package com.explorenext.booking.dto.response;

import com.explorenext.booking.enums.SeatClass;
import lombok.*;

@Data @Builder @NoArgsConstructor @AllArgsConstructor
public class BookedSeatResponse {
    private String seatNumber;
    private SeatClass seatClass;
    private String passengerName;
}
