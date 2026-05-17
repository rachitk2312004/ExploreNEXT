package com.explorenext.booking.entity;

import com.explorenext.booking.enums.DocumentType;
import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "partner_documents")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PartnerDocument extends BaseEntity {
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "partner_id", nullable = false)
    private Partner partner;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private DocumentType documentType;
    @Column(nullable = false, columnDefinition = "TEXT")
    private String documentUrl;
    @Column(nullable = false)
    private String publicId;
    @Column(nullable = false)
    private boolean verified = false;
}
