package com.explorenext.booking.dto.response;

import lombok.*;
import java.util.List;

@Data @Builder @NoArgsConstructor @AllArgsConstructor
public class BikeOperatorDetailResponse {
    private BikeOperatorResponse operator;
    private List<BikeResponse> fleet;
}
