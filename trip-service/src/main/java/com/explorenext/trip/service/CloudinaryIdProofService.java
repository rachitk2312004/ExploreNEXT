package com.explorenext.trip.service;

import com.cloudinary.Cloudinary;
import com.cloudinary.utils.ObjectUtils;
import com.explorenext.trip.config.AppProperties;
import com.explorenext.trip.entity.TripMember;
import com.explorenext.trip.exception.TripException;
import com.explorenext.trip.repository.TripMemberRepository;
import com.explorenext.trip.repository.TripRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.util.Map;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class CloudinaryIdProofService {
    private final AppProperties props;
    private final TripMemberRepository memberRepository;
    private final TripRepository tripRepository;

    @Transactional
    public String upload(UUID tripId, UUID memberId, UUID ownerId, MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new TripException("File required", HttpStatus.BAD_REQUEST);
        }
        tripRepository.findByIdAndOwnerUserIdAndDeletedFalse(tripId, ownerId)
                .orElseThrow(() -> new TripException("Trip not found", HttpStatus.NOT_FOUND));
        TripMember member = memberRepository.findByIdAndTripIdAndDeletedFalse(memberId, tripId)
                .orElseThrow(() -> new TripException("Member not found", HttpStatus.NOT_FOUND));
        if (props.getCloudinary().getCloudName() == null || props.getCloudinary().getCloudName().isBlank()) {
            member.setIdProofUrl("https://placeholder.explorenext/id-proof/" + memberId);
            memberRepository.save(member);
            return member.getIdProofUrl();
        }
        try {
            Cloudinary cloudinary = new Cloudinary(Map.of(
                    "cloud_name", props.getCloudinary().getCloudName(),
                    "api_key", props.getCloudinary().getApiKey(),
                    "api_secret", props.getCloudinary().getApiSecret()));
            @SuppressWarnings("unchecked")
            Map<String, Object> result = cloudinary.uploader().upload(file.getBytes(),
                    ObjectUtils.asMap("folder", "explorenext/trips/" + tripId + "/id-proofs", "resource_type", "auto"));
            String url = (String) result.get("secure_url");
            member.setIdProofUrl(url);
            memberRepository.save(member);
            return url;
        } catch (Exception e) {
            throw new TripException("Upload failed", HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }
}
