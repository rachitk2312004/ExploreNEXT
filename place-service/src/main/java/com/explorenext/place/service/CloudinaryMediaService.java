package com.explorenext.place.service;

import com.cloudinary.Cloudinary;
import com.cloudinary.utils.ObjectUtils;
import com.explorenext.place.config.AppProperties;
import com.explorenext.place.entity.Place;
import com.explorenext.place.entity.PlaceMedia;
import com.explorenext.place.enums.MediaType;
import com.explorenext.place.exception.PlaceException;
import com.explorenext.place.repository.PlaceMediaRepository;
import com.explorenext.place.repository.PlaceRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.util.Map;
import java.util.Set;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class CloudinaryMediaService {

    private final AppProperties props;
    private final PlaceRepository placeRepository;
    private final PlaceMediaRepository mediaRepository;

    @Transactional
    public PlaceMedia upload(UUID placeId, MultipartFile file, int displayOrder) {
        Place place = placeRepository.findById(placeId)
                .orElseThrow(() -> new PlaceException("Place not found", HttpStatus.NOT_FOUND));
        long count = mediaRepository.countByPlaceIdAndDeletedFalse(placeId);
        if (count >= props.getUpload().getMaxMediaPerPlace()) {
            throw new PlaceException("Maximum media limit reached", HttpStatus.BAD_REQUEST);
        }
        validate(file);
        try {
            Cloudinary cloudinary = new Cloudinary(Map.of(
                    "cloud_name", props.getCloudinary().getCloudName(),
                    "api_key", props.getCloudinary().getApiKey(),
                    "api_secret", props.getCloudinary().getApiSecret()));
            @SuppressWarnings("unchecked")
            Map<String, Object> result = cloudinary.uploader().upload(file.getBytes(),
                    ObjectUtils.asMap("folder", "explorenext/places/" + placeId, "resource_type", "auto"));
            String url = (String) result.get("secure_url");
            String publicId = (String) result.get("public_id");
            MediaType type = file.getContentType() != null && file.getContentType().startsWith("video")
                    ? MediaType.VIDEO : MediaType.IMAGE;
            PlaceMedia media = PlaceMedia.builder().place(place).mediaUrl(url).publicId(publicId)
                    .mediaType(type).displayOrder(displayOrder).build();
            place.getMedia().add(media);
            return mediaRepository.save(media);
        } catch (PlaceException e) {
            throw e;
        } catch (Exception e) {
            throw new PlaceException("Upload failed", HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    @Transactional
    public void deleteMedia(UUID mediaId) {
        PlaceMedia m = mediaRepository.findById(mediaId)
                .orElseThrow(() -> new PlaceException("Media not found", HttpStatus.NOT_FOUND));
        m.setDeleted(true);
        m.setDeletedAt(java.time.Instant.now());
        mediaRepository.save(m);
    }

    private void validate(MultipartFile file) {
        if (file == null || file.isEmpty()) throw new PlaceException("File required", HttpStatus.BAD_REQUEST);
        if (file.getSize() > props.getUpload().getMaxFileSizeBytes()) {
            throw new PlaceException("File too large", HttpStatus.PAYLOAD_TOO_LARGE);
        }
        String ct = file.getContentType();
        java.util.HashSet<String> allowed = new java.util.HashSet<>();
        for (String s : props.getUpload().getAllowedImageTypes().split(",")) allowed.add(s.trim());
        for (String s : props.getUpload().getAllowedVideoTypes().split(",")) allowed.add(s.trim());
        if (ct == null || !allowed.contains(ct)) {
            throw new PlaceException("Invalid file type", HttpStatus.BAD_REQUEST);
        }
    }
}
