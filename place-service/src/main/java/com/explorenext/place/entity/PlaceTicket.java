package com.explorenext.place.entity;

import jakarta.persistence.*;
import lombok.*;
import java.math.BigDecimal;

@Entity
@Table(name = "place_tickets")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class PlaceTicket extends BaseEntity {
    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "place_id", nullable = false, unique = true)
    private Place place;
    private BigDecimal entryFee;
    private String currency = "INR";
    @Column(nullable = false)
    private boolean freeEntry = false;
    private BigDecimal adultPrice;
    private BigDecimal childPrice;
    private BigDecimal foreignTouristPrice;
}
