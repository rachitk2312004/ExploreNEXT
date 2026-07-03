package com.explorenext.booking.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.*;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class RouteStopRequest {
    @NotBlank @Size(max = 255)
    private String name;
    private Double lat;
    private Double lng;
}
