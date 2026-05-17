package com.explorenext.place.dto.request;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class CategoryRequest {
    @NotBlank private String name;
    private String description;
    private String iconUrl;
    private boolean active = true;
}
