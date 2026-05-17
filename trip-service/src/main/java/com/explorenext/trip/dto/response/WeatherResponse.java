package com.explorenext.trip.dto.response;

import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDate;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class WeatherResponse {
    private LocalDate forecastDate;
    private BigDecimal tempMin;
    private BigDecimal tempMax;
    private String description;
    private Integer humidity;
    private String alertType;
    private String alertMessage;
}
