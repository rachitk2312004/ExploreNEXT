package com.explorenext.booking.dto.request;

import jakarta.validation.constraints.NotNull;
import lombok.*;

import java.util.List;
import java.util.UUID;

/** Reorder request: ordered image ids; index becomes the sort order. */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ImageReorderRequest {
    @NotNull
    private List<UUID> orderedImageIds;
}
