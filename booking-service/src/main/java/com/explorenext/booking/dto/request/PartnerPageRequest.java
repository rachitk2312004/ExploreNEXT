package com.explorenext.booking.dto.request;

import com.explorenext.booking.enums.InventoryStatus;
import com.explorenext.booking.enums.InventoryType;
import lombok.Data;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

@Data
public class PartnerPageRequest {
    private int page = 0;
    private int limit = 20;
    private String sort = "createdAt,desc";
    private String search;
    private InventoryStatus status;
    private String city;
    private InventoryType category;

    public Pageable toPageable() {
        int size = Math.min(Math.max(limit, 1), 100);
        String[] parts = sort != null ? sort.split(",") : new String[]{"createdAt", "desc"};
        String field = parts.length > 0 ? parts[0].trim() : "createdAt";
        Sort.Direction dir = parts.length > 1 && "asc".equalsIgnoreCase(parts[1].trim())
                ? Sort.Direction.ASC : Sort.Direction.DESC;
        return PageRequest.of(Math.max(page, 0), size, Sort.by(dir, field));
    }

    public String normalizedSearch() {
        if (search == null || search.isBlank()) return null;
        return search.trim();
    }
}
