package com.explorenext.booking.platform.service;

import com.cloudinary.Cloudinary;
import com.cloudinary.utils.ObjectUtils;
import com.explorenext.booking.config.AppProperties;
import com.explorenext.booking.exception.BookingException;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.util.Map;

/**
 * Reusable Cloudinary upload/delete helper usable by any module (documents,
 * images, …). Keeps Cloudinary wiring in one place.
 */
@Service
@RequiredArgsConstructor
public class CloudinaryStorageService {
    private final AppProperties props;

    public record Stored(String url, String publicId) {}

    public Stored upload(MultipartFile file, String folder) {
        if (file == null || file.isEmpty()) {
            throw new BookingException("File required", HttpStatus.BAD_REQUEST);
        }
        if (file.getSize() > props.getUpload().getMaxFileSizeBytes()) {
            throw new BookingException("File too large", HttpStatus.PAYLOAD_TOO_LARGE);
        }
        try {
            @SuppressWarnings("unchecked")
            Map<String, Object> result = cloudinary().uploader().upload(file.getBytes(),
                    ObjectUtils.asMap("folder", folder, "resource_type", "auto"));
            return new Stored((String) result.get("secure_url"), (String) result.get("public_id"));
        } catch (BookingException e) {
            throw e;
        } catch (Exception e) {
            throw new BookingException("Upload failed", HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    public void delete(String publicId) {
        if (publicId == null || publicId.isBlank()) {
            return;
        }
        try {
            cloudinary().uploader().destroy(publicId, ObjectUtils.asMap("resource_type", "auto"));
        } catch (Exception ignored) {
            // Best-effort remote cleanup; local soft delete is the source of truth.
        }
    }

    private Cloudinary cloudinary() {
        return new Cloudinary(Map.of(
                "cloud_name", props.getCloudinary().getCloudName(),
                "api_key", props.getCloudinary().getApiKey(),
                "api_secret", props.getCloudinary().getApiSecret()));
    }
}
