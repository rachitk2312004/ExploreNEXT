package com.explorenext.trip.entity;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;

@Entity
@Table(name = "budget_estimations")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@EqualsAndHashCode(callSuper = false, exclude = "trip")
@ToString(exclude = "trip")
public class BudgetEstimation extends BaseEntity {
    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "trip_id", nullable = false, unique = true)
    private Trip trip;
    @Column(name = "transport_cost", nullable = false, precision = 12, scale = 2)
    @Builder.Default
    private BigDecimal transportCost = BigDecimal.ZERO;
    @Column(name = "stay_cost", nullable = false, precision = 12, scale = 2)
    @Builder.Default
    private BigDecimal stayCost = BigDecimal.ZERO;
    @Column(name = "food_cost", nullable = false, precision = 12, scale = 2)
    @Builder.Default
    private BigDecimal foodCost = BigDecimal.ZERO;
    @Column(name = "entry_fees", nullable = false, precision = 12, scale = 2)
    @Builder.Default
    private BigDecimal entryFees = BigDecimal.ZERO;
    @Column(name = "petrol_cost", nullable = false, precision = 12, scale = 2)
    @Builder.Default
    private BigDecimal petrolCost = BigDecimal.ZERO;
    @Column(name = "rental_cost", nullable = false, precision = 12, scale = 2)
    @Builder.Default
    private BigDecimal rentalCost = BigDecimal.ZERO;
    @Column(name = "toll_cost", nullable = false, precision = 12, scale = 2)
    @Builder.Default
    private BigDecimal tollCost = BigDecimal.ZERO;
    @Column(name = "parking_cost", nullable = false, precision = 12, scale = 2)
    @Builder.Default
    private BigDecimal parkingCost = BigDecimal.ZERO;
    @Column(name = "emergency_buffer", nullable = false, precision = 12, scale = 2)
    @Builder.Default
    private BigDecimal emergencyBuffer = BigDecimal.ZERO;
    @Column(name = "total_cost", nullable = false, precision = 14, scale = 2)
    private BigDecimal totalCost;
    @Column(name = "breakdown_json", columnDefinition = "TEXT")
    private String breakdownJson;
    @Column(name = "optimization_options_json", columnDefinition = "TEXT")
    private String optimizationOptionsJson;
}
