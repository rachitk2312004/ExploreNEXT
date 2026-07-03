package com.explorenext.booking.dto.request;

import com.explorenext.booking.enums.SupportTicketCategory;
import com.explorenext.booking.enums.SupportTicketPriority;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class CreateSupportTicketRequest {
    @NotBlank
    @Size(max = 255)
    private String subject;
    @NotNull
    private SupportTicketCategory category;
    private SupportTicketPriority priority = SupportTicketPriority.MEDIUM;
    @NotBlank
    @Size(max = 5000)
    private String message;
}
