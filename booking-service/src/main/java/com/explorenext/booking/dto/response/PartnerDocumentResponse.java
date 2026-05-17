package com.explorenext.booking.dto.response;

import com.explorenext.booking.enums.DocumentType;
import lombok.Builder;
import lombok.Data;

import java.util.UUID;

@Data
@Builder
public class PartnerDocumentResponse {
    private UUID id;
    private DocumentType documentType;
    private String documentUrl;
    private boolean verified;
}
