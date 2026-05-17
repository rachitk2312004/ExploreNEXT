package com.explorenext.place.service;

import com.explorenext.place.dto.request.CategoryRequest;
import com.explorenext.place.dto.response.CategoryResponse;
import com.explorenext.place.entity.Category;
import com.explorenext.place.exception.PlaceException;
import com.explorenext.place.mapper.PlaceMapper;
import com.explorenext.place.repository.CategoryRepository;
import com.explorenext.place.util.SlugUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class CategoryService {
    private final CategoryRepository categoryRepository;
    private final PlaceMapper placeMapper;

    @Cacheable("categories")
    @Transactional(readOnly = true)
    public List<CategoryResponse> listActive() {
        return categoryRepository.findByActiveTrueAndDeletedFalseOrderByNameAsc()
                .stream().map(placeMapper::toCategory).toList();
    }

    @Transactional(readOnly = true)
    public List<CategoryResponse> listAll() {
        return categoryRepository.findByDeletedFalseOrderByNameAsc()
                .stream().map(placeMapper::toCategory).toList();
    }

    @Transactional(readOnly = true)
    public List<CategoryResponse> availableForLocation(String city) {
        return categoryRepository.findAvailableForLocation(city == null || city.isBlank() ? null : city)
                .stream().map(placeMapper::toCategory).toList();
    }

    @CacheEvict(value = "categories", allEntries = true)
    @Transactional
    public CategoryResponse create(CategoryRequest req) {
        if (categoryRepository.findBySlugAndDeletedFalse(SlugUtils.toSlug(req.getName())).isPresent()) {
            throw new PlaceException("Category slug exists", HttpStatus.CONFLICT);
        }
        Category c = Category.builder().name(req.getName()).slug(SlugUtils.toSlug(req.getName()))
                .description(req.getDescription()).iconUrl(req.getIconUrl())
                .active(req.isActive()).build();
        return placeMapper.toCategory(categoryRepository.save(c));
    }

    @CacheEvict(value = "categories", allEntries = true)
    @Transactional
    public CategoryResponse update(UUID id, CategoryRequest req) {
        Category c = categoryRepository.findById(id)
                .orElseThrow(() -> new PlaceException("Category not found", HttpStatus.NOT_FOUND));
        c.setName(req.getName());
        c.setDescription(req.getDescription());
        c.setIconUrl(req.getIconUrl());
        c.setActive(req.isActive());
        return placeMapper.toCategory(categoryRepository.save(c));
    }

    @CacheEvict(value = "categories", allEntries = true)
    @Transactional
    public void delete(UUID id) {
        Category c = categoryRepository.findById(id)
                .orElseThrow(() -> new PlaceException("Category not found", HttpStatus.NOT_FOUND));
        c.setDeleted(true);
        c.setDeletedAt(java.time.Instant.now());
        categoryRepository.save(c);
    }
}
