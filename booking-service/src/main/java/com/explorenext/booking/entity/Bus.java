package com.explorenext.booking.entity;

import com.explorenext.booking.enums.BusFleetStatus;
import com.explorenext.booking.enums.BusType;
import com.explorenext.booking.enums.SeatLayoutType;
import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "buses", indexes = @Index(name = "idx_buses_operator", columnList = "operator_id"))
@Data
@EqualsAndHashCode(callSuper = true)
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Bus extends BaseEntity {
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "operator_id", nullable = false)
    private BusOperator operator;

    @Column(nullable = false)
    private String name;
    @Column(name = "registration_number", nullable = false)
    private String registrationNumber;

    @Enumerated(EnumType.STRING)
    @Column(name = "bus_type", nullable = false)
    private BusType busType = BusType.SEATER;

    @Column(nullable = false)
    private int capacity = 40;
    @Column(columnDefinition = "TEXT")
    private String amenities;

    @Enumerated(EnumType.STRING)
    @Column(name = "layout_type", nullable = false)
    private SeatLayoutType layoutType = SeatLayoutType.TWO_BY_TWO;
    /** JSON array of seat definitions (number, row, col, seatClass, window, ladies, reserved). */
    @Column(name = "seat_layout_json", columnDefinition = "TEXT")
    private String seatLayoutJson;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private BusFleetStatus status = BusFleetStatus.ACTIVE;
    @Column(nullable = false)
    private boolean visible = true;
    private String coverImageUrl;
}
