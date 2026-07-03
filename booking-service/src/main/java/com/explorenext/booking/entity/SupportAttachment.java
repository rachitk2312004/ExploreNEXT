package com.explorenext.booking.entity;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "support_attachments")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SupportAttachment extends BaseEntity {
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "ticket_id", nullable = false)
    private SupportTicket ticket;
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "message_id")
    private SupportMessage message;
    @Column(nullable = false)
    private String fileUrl;
    @Column(nullable = false)
    private String fileName;
    private String contentType;
    private String publicId;
}
