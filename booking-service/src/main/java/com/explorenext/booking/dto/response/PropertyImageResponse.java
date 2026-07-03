package com.explorenext.booking.dto.response;

import lombok.*;

import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PropertyImageResponse {
    private UUID id;
    private String url;
    private int sortOrder;
    private boolean thumbnail;
}
