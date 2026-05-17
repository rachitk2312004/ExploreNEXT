package com.explorenext.social.service;

import com.cloudinary.Cloudinary;
import com.cloudinary.utils.ObjectUtils;
import com.explorenext.social.config.AppProperties;
import com.explorenext.social.document.MediaItem;
import com.explorenext.social.exception.SocialException;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class CloudinaryMediaService {
    private final AppProperties props;

    public List<MediaItem> uploadPostMedia(UUID userId, List<MultipartFile> files) {
        if (files == null || files.isEmpty()) {
            return List.of();
        }
        if (files.size() > props.getUpload().getMaxMediaPerPost()) {
            throw new SocialException("Too many media files", HttpStatus.BAD_REQUEST);
        }
        List<MediaItem> items = new ArrayList<>();
        Cloudinary cloudinary = cloudinary();
        for (MultipartFile file : files) {
            validate(file);
            try {
                @SuppressWarnings("unchecked")
                Map<String, Object> result = cloudinary.uploader().upload(file.getBytes(),
                        ObjectUtils.asMap("folder", "explorenext/social/" + userId, "resource_type", "auto"));
                String url = (String) result.get("secure_url");
                String resourceType = (String) result.getOrDefault("resource_type", "image");
                items.add(MediaItem.builder().url(url).type(resourceType).build());
            } catch (SocialException e) {
                throw e;
            } catch (Exception e) {
                throw new SocialException("Media upload failed", HttpStatus.INTERNAL_SERVER_ERROR);
            }
        }
        return items;
    }

    private Cloudinary cloudinary() {
        return new Cloudinary(Map.of(
                "cloud_name", props.getCloudinary().getCloudName(),
                "api_key", props.getCloudinary().getApiKey(),
                "api_secret", props.getCloudinary().getApiSecret()));
    }

    private void validate(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new SocialException("File required", HttpStatus.BAD_REQUEST);
        }
        if (file.getSize() > props.getUpload().getMaxFileSizeBytes()) {
            throw new SocialException("File too large", HttpStatus.PAYLOAD_TOO_LARGE);
        }
    }
}
