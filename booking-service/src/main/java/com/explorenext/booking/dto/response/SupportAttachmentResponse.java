package com.explorenext.booking.dto.response;

import lombok.Builder;
import lombok.Data;

import java.util.UUID;

@Data
@Builder
public class SupportAttachmentResponse {
    private UUID id;
    private String fileUrl;
    private String fileName;
    private String contentType;
}
