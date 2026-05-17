package com.explorenext.place.controller;

import com.explorenext.place.dto.request.*;
import com.explorenext.place.dto.response.*;
import com.explorenext.place.enums.PlaceStatus;
import com.explorenext.place.mapper.PlaceMapper;
import com.explorenext.place.repository.PlaceRepository;
import com.explorenext.place.security.SecurityUtils;
import com.explorenext.place.service.CategoryService;
import com.explorenext.place.service.CloudinaryMediaService;
import com.explorenext.place.service.PlaceService;
import com.explorenext.place.service.ReviewService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/admin")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
public class AdminPlaceController {

    private final PlaceService placeService;
    private final PlaceRepository placeRepository;
    private final ReviewService reviewService;
    private final CategoryService categoryService;
    private final CloudinaryMediaService mediaService;
    private final PlaceMapper placeMapper;

    @PostMapping("/places")
    public ResponseEntity<ApiResponse<PlaceDetailResponse>> create(@Valid @RequestBody CreatePlaceRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Place created", placeService.createAdmin(req)));
    }

    @GetMapping("/places")
    public ResponseEntity<ApiResponse<PageResponse<PlaceCardResponse>>> listPlaces(
            @RequestParam(required = false) PlaceStatus status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        Pageable pageable = PageRequest.of(page, size);
        return ResponseEntity.ok(ApiResponse.success("Places",
                PageResponse.from(placeService.listAdmin(status, pageable))));
    }

    @GetMapping("/places/pending")
    public ResponseEntity<ApiResponse<PageResponse<PlaceCardResponse>>> pending(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return listPlaces(PlaceStatus.PENDING, page, size);
    }

    @PutMapping("/places/{id}")
    public ResponseEntity<ApiResponse<PlaceDetailResponse>> update(
            @PathVariable UUID id, @Valid @RequestBody CreatePlaceRequest req) {
        return ResponseEntity.ok(ApiResponse.success("Place updated", placeService.updateAdmin(id, req)));
    }

    @PutMapping("/places/{id}/moderate")
    public ResponseEntity<ApiResponse<PlaceCardResponse>> moderate(
            @PathVariable UUID id, @Valid @RequestBody ModeratePlaceRequest req) {
        return ResponseEntity.ok(ApiResponse.success("Place moderated",
                placeService.moderate(id, req, SecurityUtils.currentUserId())));
    }

    @DeleteMapping("/places/{id}")
    public ResponseEntity<ApiResponse<Void>> delete(@PathVariable UUID id) {
        placeService.softDelete(id);
        return ResponseEntity.ok(ApiResponse.success("Place deleted", null));
    }

    @PostMapping(value = "/places/{placeId}/media", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ApiResponse<Void>> uploadMedia(
            @PathVariable UUID placeId,
            @RequestParam MultipartFile file,
            @RequestParam(defaultValue = "0") int order) {
        mediaService.upload(placeId, file, order);
        return ResponseEntity.ok(ApiResponse.success("Media uploaded", null));
    }

    @DeleteMapping("/places/{placeId}/media/{mediaId}")
    public ResponseEntity<ApiResponse<Void>> deleteMedia(
            @PathVariable UUID placeId, @PathVariable UUID mediaId) {
        mediaService.deleteMedia(mediaId);
        return ResponseEntity.ok(ApiResponse.success("Media deleted", null));
    }

    @PutMapping("/reviews/{id}/moderate")
    public ResponseEntity<ApiResponse<ReviewResponse>> moderateReview(
            @PathVariable UUID id,
            @RequestParam boolean approved,
            @RequestParam(required = false) String reason) {
        return ResponseEntity.ok(ApiResponse.success("Review moderated",
                reviewService.moderateReview(id, approved, reason, SecurityUtils.currentUserId())));
    }

    @GetMapping("/categories")
    public ResponseEntity<ApiResponse<java.util.List<CategoryResponse>>> listCategories() {
        return ResponseEntity.ok(ApiResponse.success("Categories", categoryService.listAll()));
    }

    @PostMapping("/categories")
    public ResponseEntity<ApiResponse<CategoryResponse>> createCategory(@Valid @RequestBody CategoryRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Category created", categoryService.create(req)));
    }

    @PutMapping("/categories/{id}")
    public ResponseEntity<ApiResponse<CategoryResponse>> updateCategory(
            @PathVariable UUID id, @Valid @RequestBody CategoryRequest req) {
        return ResponseEntity.ok(ApiResponse.success("Category updated", categoryService.update(id, req)));
    }

    @DeleteMapping("/categories/{id}")
    public ResponseEntity<ApiResponse<Void>> deleteCategory(@PathVariable UUID id) {
        categoryService.delete(id);
        return ResponseEntity.ok(ApiResponse.success("Category deleted", null));
    }
}
