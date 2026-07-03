package com.explorenext.booking.service;

import com.explorenext.booking.dto.response.AmenityResponse;
import com.explorenext.booking.entity.Amenity;
import com.explorenext.booking.exception.BookingException;
import com.explorenext.booking.repository.AmenityRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/** Master amenity catalog + validation/normalization of amenity keys. */
@Service
@RequiredArgsConstructor
public class AmenityService {
    private final AmenityRepository amenityRepository;
    private final HotelMapper mapper;

    public List<AmenityResponse> list() {
        return amenityRepository.findByActiveTrueAndDeletedFalseOrderByCategoryAscLabelAsc()
                .stream().map(mapper::toAmenity).collect(Collectors.toList());
    }

    public List<Amenity> entities() {
        return amenityRepository.findByActiveTrueAndDeletedFalseOrderByCategoryAscLabelAsc();
    }

    /**
     * Normalizes requested amenity keys (upper-case, de-duplicated) and validates
     * each against the active catalog. Unknown keys are auto-registered so partners
     * can add future amenities without a schema change.
     */
    @Transactional
    public List<String> normalizeAndRegister(List<String> requested) {
        if (requested == null || requested.isEmpty()) {
            return List.of();
        }
        Set<String> known = entities().stream().map(Amenity::getKey).collect(Collectors.toSet());
        return requested.stream()
                .filter(k -> k != null && !k.isBlank())
                .map(k -> k.trim().toUpperCase().replace(' ', '_'))
                .distinct()
                .peek(key -> {
                    if (!known.contains(key) && !amenityRepository.existsByKeyAndDeletedFalse(key)) {
                        amenityRepository.save(Amenity.builder()
                                .key(key)
                                .label(toLabel(key))
                                .category("CUSTOM")
                                .active(true)
                                .build());
                        known.add(key);
                    }
                })
                .collect(Collectors.toList());
    }

    public void requireValid(List<String> keys) {
        if (keys == null) {
            return;
        }
        for (String k : keys) {
            if (k == null || k.isBlank() || k.length() > 64) {
                throw new BookingException("Invalid amenity key: " + k, HttpStatus.BAD_REQUEST);
            }
        }
    }

    private String toLabel(String key) {
        String[] parts = key.toLowerCase().split("_");
        StringBuilder sb = new StringBuilder();
        for (String p : parts) {
            if (p.isEmpty()) {
                continue;
            }
            sb.append(Character.toUpperCase(p.charAt(0))).append(p.substring(1)).append(' ');
        }
        return sb.toString().trim();
    }
}
