package com.explorenext.booking.dto.response;

import lombok.Builder;
import lombok.Data;

import java.util.UUID;

@Data
@Builder
public class InventoryMediaResponse {
    private UUID id;
    private String mediaUrl;
    private String mediaType;
    private int displayOrder;
}
