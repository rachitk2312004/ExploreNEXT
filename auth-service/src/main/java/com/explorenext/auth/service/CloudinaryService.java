package com.explorenext.auth.service;

import com.cloudinary.Cloudinary;
import com.cloudinary.utils.ObjectUtils;
import com.explorenext.auth.config.AppProperties;
import com.explorenext.auth.exception.AuthException;
import com.explorenext.auth.exception.ErrorCode;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.Arrays;
import java.util.Map;
import java.util.Set;

@Slf4j
@Service
public class CloudinaryService {

    private final Cloudinary cloudinary;
    private final AppProperties appProperties;
    private final Set<String> allowedContentTypes;

    public CloudinaryService(AppProperties appProperties) {
        this.appProperties = appProperties;
        this.allowedContentTypes = Set.of(appProperties.getUpload().getAllowedContentTypes().split(","));
        this.cloudinary = new Cloudinary(Map.of(
                "cloud_name", appProperties.getCloudinary().getCloudName(),
                "api_key", appProperties.getCloudinary().getApiKey(),
                "api_secret", appProperties.getCloudinary().getApiSecret()
        ));
    }

    public UploadResult upload(MultipartFile file, String folder) {
        validateFile(file);
        try {
            @SuppressWarnings("unchecked")
            Map<String, Object> result = cloudinary.uploader().upload(file.getBytes(),
                    ObjectUtils.asMap("folder", "explorenext/" + folder, "resource_type", "auto"));
            return new UploadResult(
                    (String) result.get("secure_url"),
                    (String) result.get("public_id"),
                    file.getOriginalFilename(),
                    file.getContentType(),
                    file.getSize()
            );
        } catch (IOException e) {
            log.error("Cloudinary upload failed", e);
            throw new AuthException("Failed to upload file", ErrorCode.FILE_UPLOAD_ERROR, HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    private void validateFile(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new AuthException("File is required", ErrorCode.FILE_UPLOAD_ERROR, HttpStatus.BAD_REQUEST);
        }
        if (file.getSize() > appProperties.getUpload().getMaxSizeBytes()) {
            throw new AuthException("File exceeds maximum size of 5MB", ErrorCode.FILE_UPLOAD_ERROR, HttpStatus.PAYLOAD_TOO_LARGE);
        }
        String contentType = file.getContentType();
        if (contentType == null || !allowedContentTypes.contains(contentType)) {
            throw new AuthException("Invalid file type. Allowed: JPG, PNG, PDF",
                    ErrorCode.FILE_UPLOAD_ERROR, HttpStatus.BAD_REQUEST);
        }
        String filename = file.getOriginalFilename();
        if (filename != null) {
            String ext = filename.substring(filename.lastIndexOf('.') + 1).toLowerCase();
            if (!Arrays.asList("jpg", "jpeg", "png", "pdf").contains(ext)) {
                throw new AuthException("Invalid file extension", ErrorCode.FILE_UPLOAD_ERROR, HttpStatus.BAD_REQUEST);
            }
        }
    }

    public record UploadResult(String url, String publicId, String originalFileName, String contentType, long sizeBytes) {
    }
}
