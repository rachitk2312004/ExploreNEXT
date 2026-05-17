package com.explorenext.booking.controller;

import com.explorenext.booking.dto.request.*;
import com.explorenext.booking.dto.response.*;
import com.explorenext.booking.security.SecurityUtils;
import com.explorenext.booking.service.InventoryService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/inventories")
@RequiredArgsConstructor
@Tag(name = "Inventories")
public class InventoryController {
    private final InventoryService inventoryService;

    @GetMapping("/search")
    public ResponseEntity<ApiResponse<PageResponse<InventoryCardResponse>>> search(@ModelAttribute InventorySearchRequest req) {
        return ResponseEntity.ok(ApiResponse.success("Inventories", inventoryService.search(req)));
    }

    /** Literal path before /{id} so "mine" is not captured as a UUID path variable. */
    @GetMapping("/mine")
    public ResponseEntity<ApiResponse<PageResponse<InventoryCardResponse>>> mine(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(ApiResponse.success("Partner inventories",
                inventoryService.listByPartner(SecurityUtils.currentUserId(), page, size)));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<InventoryDetailResponse>> getById(@PathVariable UUID id) {
        return ResponseEntity.ok(ApiResponse.success("Inventory details", inventoryService.getById(id)));
    }

    @PostMapping
    public ResponseEntity<ApiResponse<InventoryDetailResponse>> create(@Valid @RequestBody CreateInventoryRequest req) {
        var response = inventoryService.create(req, SecurityUtils.currentUserId());
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.success("Inventory created", response));
    }

    @PutMapping("/{id}")
    public ResponseEntity<ApiResponse<InventoryDetailResponse>> update(
            @PathVariable UUID id,
            @Valid @RequestBody UpdateInventoryRequest req) {
        return ResponseEntity.ok(ApiResponse.success("Inventory updated",
                inventoryService.update(id, req, SecurityUtils.currentUserId())));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponse<Void>> delete(@PathVariable UUID id) {
        inventoryService.delete(id, SecurityUtils.currentUserId());
        return ResponseEntity.ok(ApiResponse.success("Inventory deleted", null));
    }

    @PostMapping(value = "/{id}/media", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ApiResponse<InventoryMediaResponse>> uploadMedia(
            @PathVariable UUID id,
            @RequestParam MultipartFile file,
            @RequestParam(defaultValue = "0") int order) {
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.success("Media uploaded",
                inventoryService.uploadMedia(id, file, order, SecurityUtils.currentUserId())));
    }

    @PostMapping("/{id}/availability")
    public ResponseEntity<ApiResponse<AvailabilitySlotResponse>> addSlot(
            @PathVariable UUID id,
            @Valid @RequestBody AvailabilitySlotRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.success("Slot added",
                inventoryService.addAvailabilitySlot(id, req, SecurityUtils.currentUserId())));
    }
}
