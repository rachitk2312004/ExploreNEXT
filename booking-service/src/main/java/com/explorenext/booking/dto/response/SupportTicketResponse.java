package com.explorenext.booking.dto.response;

import com.explorenext.booking.enums.SupportTicketCategory;
import com.explorenext.booking.enums.SupportTicketPriority;
import com.explorenext.booking.enums.SupportTicketStatus;
import lombok.Builder;
import lombok.Data;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Data
@Builder
public class SupportTicketResponse {
    private UUID id;
    private String subject;
    private SupportTicketCategory category;
    private SupportTicketPriority priority;
    private SupportTicketStatus status;
    private List<SupportMessageResponse> messages;
    private List<SupportAttachmentResponse> attachments;
    private Instant createdAt;
    private Instant updatedAt;
}
