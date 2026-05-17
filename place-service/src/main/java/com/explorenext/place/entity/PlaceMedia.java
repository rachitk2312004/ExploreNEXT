package com.explorenext.place.entity;

import com.explorenext.place.enums.MediaType;
import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "place_media")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class PlaceMedia extends BaseEntity {
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "place_id", nullable = false)
    private Place place;
    @Column(nullable = false)
    private String mediaUrl;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private MediaType mediaType;
    private String thumbnailUrl;
    @Column(nullable = false)
    private String publicId;
    @Column(nullable = false)
    private int displayOrder = 0;
}
