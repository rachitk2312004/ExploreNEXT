package com.explorenext.booking.service;

import com.cloudinary.Cloudinary;
import com.cloudinary.utils.ObjectUtils;
import com.explorenext.booking.config.AppProperties;
import com.explorenext.booking.dto.response.PropertyImageResponse;
import com.explorenext.booking.entity.PropertyImage;
import com.explorenext.booking.exception.BookingException;
import com.explorenext.booking.repository.PropertyImageRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Polymorphic image manager for accommodation owners (HOTEL, HOTEL_ROOM, ...).
 * Handles upload to Cloudinary, ordering, thumbnail selection, and deletion.
 * Compression is delegated to Cloudinary transformations on upload.
 */
@Service
@RequiredArgsConstructor
public class PropertyImageService {
    public static final String OWNER_HOTEL = "HOTEL";
    public static final String OWNER_HOTEL_ROOM = "HOTEL_ROOM";
    public static final String OWNER_HOSTEL = "HOSTEL";
    public static final String OWNER_HOSTEL_PRIVATE_ROOM = "HOSTEL_PRIVATE_ROOM";
    public static final String OWNER_HOUSE = "HOUSE";
    public static final String OWNER_TAXI_OPERATOR = "TAXI_OPERATOR";
    public static final String OWNER_TAXI_VEHICLE = "TAXI_VEHICLE";
    public static final String OWNER_BUS_OPERATOR = "BUS_OPERATOR";
    public static final String OWNER_BUS = "BUS";
    public static final String OWNER_BIKE_OPERATOR = "BIKE_OPERATOR";
    public static final String OWNER_BIKE = "BIKE";
    public static final String OWNER_CAR_OPERATOR = "CAR_OPERATOR";
    public static final String OWNER_CAR = "CAR";

    private final AppProperties props;
    private final PropertyImageRepository imageRepository;
    private final HotelMapper mapper;

    public List<PropertyImageResponse> list(String ownerType, UUID ownerId) {
        return imageRepository.findByOwnerTypeAndOwnerIdAndDeletedFalseOrderBySortOrderAsc(ownerType, ownerId)
                .stream().map(mapper::toImage).collect(Collectors.toList());
    }

    public List<PropertyImage> listEntities(String ownerType, UUID ownerId) {
        return imageRepository.findByOwnerTypeAndOwnerIdAndDeletedFalseOrderBySortOrderAsc(ownerType, ownerId);
    }

    @Transactional
    public PropertyImageResponse upload(String ownerType, UUID ownerId, MultipartFile file) {
        validate(file);
        long existing = imageRepository.countByOwnerTypeAndOwnerIdAndDeletedFalse(ownerType, ownerId);
        if (existing >= props.getHotel().getMaxImagesPerOwner()) {
            throw new BookingException("Image limit reached (" + props.getHotel().getMaxImagesPerOwner() + ")",
                    HttpStatus.BAD_REQUEST);
        }
        try {
            Cloudinary cloudinary = new Cloudinary(Map.of(
                    "cloud_name", props.getCloudinary().getCloudName(),
                    "api_key", props.getCloudinary().getApiKey(),
                    "api_secret", props.getCloudinary().getApiSecret()));
            @SuppressWarnings("unchecked")
            Map<String, Object> result = cloudinary.uploader().upload(file.getBytes(),
                    ObjectUtils.asMap(
                            "folder", "explorenext/" + ownerType.toLowerCase() + "/" + ownerId,
                            "resource_type", "image",
                            "quality", "auto:good",
                            "fetch_format", "auto"));
            PropertyImage img = PropertyImage.builder()
                    .ownerType(ownerType)
                    .ownerId(ownerId)
                    .url((String) result.get("secure_url"))
                    .publicId((String) result.get("public_id"))
                    .sortOrder((int) existing)
                    .thumbnail(existing == 0)
                    .build();
            return mapper.toImage(imageRepository.save(img));
        } catch (BookingException e) {
            throw e;
        } catch (Exception e) {
            throw new BookingException("Image upload failed", HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    @Transactional
    public void delete(String ownerType, UUID ownerId, UUID imageId) {
        PropertyImage img = requireOwned(ownerType, ownerId, imageId);
        boolean wasThumb = img.isThumbnail();
        img.setDeleted(true);
        img.setDeletedAt(java.time.Instant.now());
        imageRepository.save(img);
        if (wasThumb) {
            List<PropertyImage> remaining = imageRepository
                    .findByOwnerTypeAndOwnerIdAndDeletedFalseOrderBySortOrderAsc(ownerType, ownerId);
            if (!remaining.isEmpty()) {
                PropertyImage first = remaining.get(0);
                first.setThumbnail(true);
                imageRepository.save(first);
            }
        }
    }

    @Transactional
    public List<PropertyImageResponse> reorder(String ownerType, UUID ownerId, List<UUID> orderedIds) {
        List<PropertyImage> images = imageRepository
                .findByOwnerTypeAndOwnerIdAndDeletedFalseOrderBySortOrderAsc(ownerType, ownerId);
        Map<UUID, PropertyImage> byId = images.stream().collect(Collectors.toMap(PropertyImage::getId, i -> i));
        int order = 0;
        for (UUID id : orderedIds) {
            PropertyImage img = byId.get(id);
            if (img != null) {
                img.setSortOrder(order++);
                imageRepository.save(img);
            }
        }
        return list(ownerType, ownerId);
    }

    @Transactional
    public List<PropertyImageResponse> setThumbnail(String ownerType, UUID ownerId, UUID imageId) {
        List<PropertyImage> images = imageRepository
                .findByOwnerTypeAndOwnerIdAndDeletedFalseOrderBySortOrderAsc(ownerType, ownerId);
        boolean found = false;
        for (PropertyImage img : images) {
            boolean isTarget = img.getId().equals(imageId);
            img.setThumbnail(isTarget);
            imageRepository.save(img);
            found = found || isTarget;
        }
        if (!found) {
            throw new BookingException("Image not found", HttpStatus.NOT_FOUND);
        }
        return list(ownerType, ownerId);
    }

    private PropertyImage requireOwned(String ownerType, UUID ownerId, UUID imageId) {
        PropertyImage img = imageRepository.findByIdAndDeletedFalse(imageId)
                .orElseThrow(() -> new BookingException("Image not found", HttpStatus.NOT_FOUND));
        if (!img.getOwnerType().equals(ownerType) || !img.getOwnerId().equals(ownerId)) {
            throw new BookingException("Image does not belong to this resource", HttpStatus.FORBIDDEN);
        }
        return img;
    }

    private void validate(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BookingException("Image file required", HttpStatus.BAD_REQUEST);
        }
        if (file.getSize() > props.getUpload().getMaxFileSizeBytes()) {
            throw new BookingException("Image too large", HttpStatus.PAYLOAD_TOO_LARGE);
        }
        String type = file.getContentType();
        List<String> allowed = List.of(props.getUpload().getAllowedImageTypes().split(","));
        if (type == null || allowed.stream().noneMatch(a -> a.trim().equalsIgnoreCase(type))) {
            throw new BookingException("Unsupported image type", HttpStatus.UNSUPPORTED_MEDIA_TYPE);
        }
    }
}
