package com.explorenext.place.controller;

import com.explorenext.place.dto.response.ApiResponse;
import com.explorenext.place.dto.response.CategoryResponse;
import com.explorenext.place.service.CategoryService;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/categories")
@RequiredArgsConstructor
@Tag(name = "Categories")
public class CategoryController {

    private final CategoryService categoryService;

    @GetMapping
    public ResponseEntity<ApiResponse<List<CategoryResponse>>> list() {
        return ResponseEntity.ok(ApiResponse.success("Categories", categoryService.listActive()));
    }

    @GetMapping("/available")
    public ResponseEntity<ApiResponse<List<CategoryResponse>>> available(@RequestParam(required = false) String city) {
        return ResponseEntity.ok(ApiResponse.success("Available categories for location", categoryService.availableForLocation(city)));
    }
}
