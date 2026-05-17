package com.explorenext.trip.entity;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDate;

@Entity
@Table(name = "trip_weather", uniqueConstraints = @UniqueConstraint(columnNames = {"trip_id", "forecast_date"}))
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@EqualsAndHashCode(callSuper = false, exclude = "trip")
@ToString(exclude = "trip")
public class TripWeather extends BaseEntity {
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "trip_id", nullable = false)
    private Trip trip;
    @Column(name = "forecast_date", nullable = false)
    private LocalDate forecastDate;
    @Column(name = "temp_min", precision = 5, scale = 2)
    private BigDecimal tempMin;
    @Column(name = "temp_max", precision = 5, scale = 2)
    private BigDecimal tempMax;
    private String description;
    private Integer humidity;
    @Column(name = "alert_type")
    private String alertType;
    @Column(name = "alert_message", columnDefinition = "TEXT")
    private String alertMessage;
    @Column(name = "raw_json", columnDefinition = "TEXT")
    private String rawJson;
}
