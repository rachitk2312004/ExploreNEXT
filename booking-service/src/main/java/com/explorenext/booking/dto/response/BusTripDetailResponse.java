package com.explorenext.booking.dto.response;

import lombok.*;

import java.util.List;

@Data @Builder @NoArgsConstructor @AllArgsConstructor
public class BusTripDetailResponse {
    private BusTripResponse trip;
    private List<SeatDefinitionResponse> seats;
    private List<String> bookedSeatNumbers;
}
