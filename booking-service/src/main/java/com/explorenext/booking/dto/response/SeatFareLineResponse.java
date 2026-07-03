package com.explorenext.booking.dto.response;

import lombok.*;

import java.math.BigDecimal;

@Data @Builder @NoArgsConstructor @AllArgsConstructor
public class SeatFareLineResponse {
    private String seatNumber;
    private BigDecimal amount;
}
