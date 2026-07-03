package com.explorenext.booking.service;

import com.cloudinary.Cloudinary;
import com.cloudinary.utils.ObjectUtils;
import com.explorenext.booking.config.AppProperties;
import com.explorenext.booking.dto.request.SuggestPlaceRequest;
import com.explorenext.booking.dto.response.PlaceSuggestionResponse;
import com.explorenext.booking.entity.Partner;
import com.explorenext.booking.entity.PlaceSuggestion;
import com.explorenext.booking.enums.PlaceSuggestionStatus;
import com.explorenext.booking.exception.BookingException;
import com.explorenext.booking.repository.PlaceSuggestionRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class PartnerPlaceSuggestionService {
    private final PlaceSuggestionRepository suggestionRepository;
    private final BookingMapper mapper;
    private final AppProperties props;

    @Transactional
    public PlaceSuggestionResponse suggest(Partner partner, SuggestPlaceRequest req, MultipartFile[] imageFiles) {
        String name = req.getName().trim();
        String city = req.getCity().trim();
        if (suggestionRepository.existsByPartnerIdAndNameIgnoreCaseAndCityIgnoreCaseAndDeletedFalseAndStatus(
                partner.getId(), name, city, PlaceSuggestionStatus.PENDING)) {
            throw new BookingException("A pending suggestion for this place already exists", HttpStatus.CONFLICT);
        }

        List<String> imageUrls = new ArrayList<>();
        if (req.getImages() != null) {
            imageUrls.addAll(req.getImages().stream().map(String::trim).filter(s -> !s.isBlank()).toList());
        }
        if (imageFiles != null) {
            for (MultipartFile file : imageFiles) {
                if (file != null && !file.isEmpty()) {
                    imageUrls.add(uploadImage(partner.getId(), file));
                }
            }
        }

        PlaceSuggestion suggestion = PlaceSuggestion.builder()
                .partner(partner)
                .name(name)
                .address(req.getAddress() != null ? req.getAddress().trim() : null)
                .city(city)
                .state(req.getState() != null ? req.getState().trim() : null)
                .description(req.getDescription() != null ? req.getDescription().trim() : null)
                .estimatedPrice(req.getEstimatedPrice())
                .contactNumber(req.getContactNumber())
                .status(PlaceSuggestionStatus.PENDING)
                .imageUrls(imageUrls.isEmpty() ? null : String.join(",", imageUrls))
                .build();
        return mapper.toPlaceSuggestion(suggestionRepository.save(suggestion));
    }

    private String uploadImage(java.util.UUID partnerId, MultipartFile file) {
        if (file.getSize() > props.getUpload().getMaxFileSizeBytes()) {
            throw new BookingException("Image exceeds maximum size", HttpStatus.BAD_REQUEST);
        }
        String contentType = file.getContentType();
        if (contentType == null || !contentType.startsWith("image/")) {
            throw new BookingException("Only image files are allowed", HttpStatus.BAD_REQUEST);
        }
        try {
            Cloudinary cloudinary = new Cloudinary(Map.of(
                    "cloud_name", props.getCloudinary().getCloudName(),
                    "api_key", props.getCloudinary().getApiKey(),
                    "api_secret", props.getCloudinary().getApiSecret()));
            @SuppressWarnings("unchecked")
            Map<String, Object> result = cloudinary.uploader().upload(file.getBytes(),
                    ObjectUtils.asMap("folder", "explorenext/place-suggestions/" + partnerId));
            return (String) result.get("secure_url");
        } catch (BookingException e) {
            throw e;
        } catch (Exception e) {
            throw new BookingException("Image upload failed", HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }
}
