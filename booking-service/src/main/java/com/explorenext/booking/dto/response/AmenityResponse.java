package com.explorenext.booking.dto.response;

import lombok.*;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AmenityResponse {
    private String key;
    private String label;
    private String category;
    private String icon;
}
