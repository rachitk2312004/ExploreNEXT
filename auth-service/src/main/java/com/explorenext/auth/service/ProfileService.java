package com.explorenext.auth.service;

import com.explorenext.auth.dto.request.CompleteProfileRequest;
import com.explorenext.auth.dto.request.UpdateProfileRequest;
import com.explorenext.auth.dto.response.UserResponse;
import com.explorenext.auth.entity.User;
import com.explorenext.auth.entity.UserProfile;
import com.explorenext.auth.entity.VerificationDocument;
import com.explorenext.auth.enums.DocumentType;
import com.explorenext.auth.enums.IdentityType;
import com.explorenext.auth.exception.AuthException;
import com.explorenext.auth.exception.ErrorCode;
import com.explorenext.auth.mapper.UserMapper;
import com.explorenext.auth.repository.UserRepository;
import com.explorenext.auth.util.ValidationUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.util.UUID;

@Service
@RequiredArgsConstructor
public class ProfileService {

    private final UserRepository userRepository;
    private final UserMapper userMapper;
    private final CloudinaryService cloudinaryService;

    @Transactional(readOnly = true)
    public UserResponse getCurrentUser(UUID userId) {
        User user = userRepository.findByIdWithRoles(userId)
                .orElseThrow(() -> new AuthException("User not found", ErrorCode.RESOURCE_NOT_FOUND, HttpStatus.NOT_FOUND));
        return userMapper.toResponse(user);
    }

    @Transactional
    public UserResponse completeProfile(UUID userId, CompleteProfileRequest request) {
        User user = userRepository.findByIdWithRoles(userId)
                .orElseThrow(() -> new AuthException("User not found", ErrorCode.RESOURCE_NOT_FOUND, HttpStatus.NOT_FOUND));

        UserProfile profile = user.getUserProfile();
        if (profile == null) {
            profile = UserProfile.builder().user(user).build();
            user.setUserProfile(profile);
        }

        if (user.getPhoneNumber() == null || user.getPhoneNumber().isBlank()) {
            if (request.getPhoneNumber() == null || request.getPhoneNumber().isBlank()) {
                throw new AuthException("Phone number is required to complete your profile",
                        ErrorCode.VALIDATION_ERROR, HttpStatus.BAD_REQUEST);
            }
            if (userRepository.existsByPhoneNumberAndDeletedFalse(request.getPhoneNumber())) {
                throw new AuthException("Phone number already registered", ErrorCode.DUPLICATE_RESOURCE, HttpStatus.CONFLICT);
            }
            user.setPhoneNumber(request.getPhoneNumber());
            if (request.getCountryCode() != null) {
                user.setCountryCode(request.getCountryCode());
            }
        }

        if (request.getDateOfBirth() != null) {
            profile.setDateOfBirth(request.getDateOfBirth());
        }
        if (request.getGender() != null) {
            profile.setGender(request.getGender());
        }
        if (request.getNationality() != null && !request.getNationality().isBlank()) {
            profile.setNationality(request.getNationality());
        }
        if (request.getInterests() != null) {
            profile.setInterests(request.getInterests());
        }
        if (request.getIdentityType() != null) {
            profile.setIdentityType(request.getIdentityType());

            if (request.getIdentityType() == IdentityType.INDIAN) {
                if (request.getAadhaarNumber() != null && !request.getAadhaarNumber().isBlank()) {
                    if (!ValidationUtils.isValidAadhaar(request.getAadhaarNumber())) {
                        throw new AuthException("Invalid Aadhaar number format", ErrorCode.VALIDATION_ERROR, HttpStatus.BAD_REQUEST);
                    }
                    profile.setAadhaarNumber(request.getAadhaarNumber());
                }
            } else if (request.getIdentityType() == IdentityType.FOREIGN) {
                if (request.getPassportNumber() != null && !request.getPassportNumber().isBlank()) {
                    profile.setPassportNumber(request.getPassportNumber());
                }
            }
        }

        user.setProfileCompleted(true);
        userRepository.save(user);
        return userMapper.toResponse(user);
    }

    @Transactional
    public UserResponse updateProfile(UUID userId, UpdateProfileRequest request) {
        User user = userRepository.findByIdWithRoles(userId)
                .orElseThrow(() -> new AuthException("User not found", ErrorCode.RESOURCE_NOT_FOUND, HttpStatus.NOT_FOUND));

        if (request.getFullName() != null) {
            user.setFullName(request.getFullName());
        }

        UserProfile profile = user.getUserProfile();
        if (profile != null) {
            if (request.getDateOfBirth() != null) profile.setDateOfBirth(request.getDateOfBirth());
            if (request.getGender() != null) profile.setGender(request.getGender());
            if (request.getNationality() != null) profile.setNationality(request.getNationality());
            if (request.getInterests() != null) profile.setInterests(request.getInterests());
        }

        userRepository.save(user);
        return userMapper.toResponse(user);
    }

    @Transactional
    public UserResponse uploadDocument(UUID userId, MultipartFile file, DocumentType documentType) {
        User user = userRepository.findByIdWithRoles(userId)
                .orElseThrow(() -> new AuthException("User not found", ErrorCode.RESOURCE_NOT_FOUND, HttpStatus.NOT_FOUND));

        UserProfile profile = user.getUserProfile();
        if (profile == null) {
            throw new AuthException("Complete profile first", ErrorCode.BAD_REQUEST, HttpStatus.BAD_REQUEST);
        }

        CloudinaryService.UploadResult result = cloudinaryService.upload(file, "verification/" + userId);

        if (documentType == DocumentType.PROFILE_PICTURE) {
            profile.setProfilePictureUrl(result.url());
        } else {
            VerificationDocument doc = VerificationDocument.builder()
                    .userProfile(profile)
                    .documentType(documentType)
                    .fileUrl(result.url())
                    .publicId(result.publicId())
                    .originalFileName(result.originalFileName())
                    .contentType(result.contentType())
                    .fileSizeBytes(result.sizeBytes())
                    .build();
            profile.getVerificationDocuments().add(doc);
        }

        userRepository.save(user);
        return userMapper.toResponse(user);
    }
}
