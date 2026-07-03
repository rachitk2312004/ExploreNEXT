package com.explorenext.booking.dto.response;

import lombok.*;
import java.util.List;

@Data @Builder @NoArgsConstructor @AllArgsConstructor
public class CarOperatorDetailResponse {
    private CarOperatorResponse operator;
    private List<CarResponse> fleet;
}
