package com.explorenext.booking.entity;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "inventory_media")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class InventoryMedia extends BaseEntity {
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "inventory_id", nullable = false)
    private Inventory inventory;
    @Column(nullable = false, columnDefinition = "TEXT")
    private String mediaUrl;
    @Column(nullable = false)
    private String mediaType = "IMAGE";
    private String thumbnailUrl;
    @Column(nullable = false)
    private String publicId;
    @Column(nullable = false)
    private int displayOrder = 0;
}
