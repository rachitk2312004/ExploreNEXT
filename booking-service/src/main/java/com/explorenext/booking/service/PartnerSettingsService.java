package com.explorenext.booking.service;

import com.cloudinary.Cloudinary;
import com.cloudinary.utils.ObjectUtils;
import com.explorenext.booking.config.AppProperties;
import com.explorenext.booking.dto.request.UpdatePartnerSettingsRequest;
import com.explorenext.booking.dto.response.PartnerSettingsResponse;
import com.explorenext.booking.entity.Partner;
import com.explorenext.booking.entity.PartnerSettings;
import com.explorenext.booking.exception.BookingException;
import com.explorenext.booking.repository.PartnerRepository;
import com.explorenext.booking.repository.PartnerSettingsRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.util.Map;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class PartnerSettingsService {
    private final PartnerSettingsRepository settingsRepository;
    private final PartnerRepository partnerRepository;
    private final AuthInternalClient authInternalClient;
    private final AppProperties props;

    @Transactional(readOnly = true)
    public PartnerSettingsResponse getSettings(Partner partner) {
        PartnerSettings settings = getOrCreateSettings(partner);
        AuthInternalClient.UserSummary user = authInternalClient.getUserSummary(partner.getUserId());
        return PartnerSettingsResponse.builder()
                .fullName(user != null ? user.fullName() : null)
                .email(user != null ? user.email() : partner.getContactEmail())
                .businessName(partner.getBusinessName())
                .gstNumber(settings.getGstNumber())
                .bankAccountName(settings.getBankAccountName())
                .bankAccountNumber(settings.getBankAccountNumber())
                .bankIfsc(settings.getBankIfsc())
                .bankName(settings.getBankName())
                .upiId(settings.getUpiId())
                .contactEmail(partner.getContactEmail())
                .contactPhone(partner.getContactPhone())
                .profileImageUrl(settings.getProfileImageUrl())
                .notifyBookings(settings.isNotifyBookings())
                .notifyReviews(settings.isNotifyReviews())
                .notifyPayouts(settings.isNotifyPayouts())
                .notifyMarketing(settings.isNotifyMarketing())
                .updatedAt(settings.getUpdatedAt())
                .build();
    }

    @Transactional
    public PartnerSettingsResponse updateSettings(Partner partner, UpdatePartnerSettingsRequest req) {
        PartnerSettings settings = getOrCreateSettings(partner);

        if (req.getBusinessName() != null && !req.getBusinessName().isBlank()) {
            partner.setBusinessName(req.getBusinessName().trim());
        }
        if (req.getContactEmail() != null && !req.getContactEmail().isBlank()) {
            partner.setContactEmail(req.getContactEmail().trim().toLowerCase());
        }
        if (req.getContactPhone() != null) {
            partner.setContactPhone(req.getContactPhone().trim());
        }
        partnerRepository.save(partner);

        if (req.getGstNumber() != null) settings.setGstNumber(req.getGstNumber().trim());
        if (req.getBankAccountName() != null) settings.setBankAccountName(req.getBankAccountName().trim());
        if (req.getBankAccountNumber() != null) settings.setBankAccountNumber(req.getBankAccountNumber().trim());
        if (req.getBankIfsc() != null) settings.setBankIfsc(req.getBankIfsc().trim());
        if (req.getBankName() != null) settings.setBankName(req.getBankName().trim());
        if (req.getUpiId() != null) settings.setUpiId(req.getUpiId().trim());
        if (req.getNotifyBookings() != null) settings.setNotifyBookings(req.getNotifyBookings());
        if (req.getNotifyReviews() != null) settings.setNotifyReviews(req.getNotifyReviews());
        if (req.getNotifyPayouts() != null) settings.setNotifyPayouts(req.getNotifyPayouts());
        if (req.getNotifyMarketing() != null) settings.setNotifyMarketing(req.getNotifyMarketing());
        settingsRepository.save(settings);

        if (req.getFullName() != null && !req.getFullName().isBlank()) {
            authInternalClient.updateFullName(partner.getUserId(), req.getFullName().trim());
        }
        if (req.getCurrentPassword() != null && req.getNewPassword() != null) {
            authInternalClient.changePassword(partner.getUserId(), req.getCurrentPassword(), req.getNewPassword());
        }

        return getSettings(partner);
    }

    @Transactional
    public PartnerSettingsResponse uploadProfileImage(Partner partner, MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BookingException("Profile image is required", HttpStatus.BAD_REQUEST);
        }
        if (file.getSize() > props.getUpload().getMaxFileSizeBytes()) {
            throw new BookingException("Image exceeds maximum size", HttpStatus.BAD_REQUEST);
        }
        String contentType = file.getContentType();
        if (contentType == null || !contentType.startsWith("image/")) {
            throw new BookingException("Only image files are allowed", HttpStatus.BAD_REQUEST);
        }
        PartnerSettings settings = getOrCreateSettings(partner);
        try {
            Cloudinary cloudinary = new Cloudinary(Map.of(
                    "cloud_name", props.getCloudinary().getCloudName(),
                    "api_key", props.getCloudinary().getApiKey(),
                    "api_secret", props.getCloudinary().getApiSecret()));
            @SuppressWarnings("unchecked")
            Map<String, Object> result = cloudinary.uploader().upload(file.getBytes(),
                    ObjectUtils.asMap("folder", "explorenext/partners/" + partner.getId()));
            settings.setProfileImageUrl((String) result.get("secure_url"));
            settings.setProfileImagePublicId((String) result.get("public_id"));
            settingsRepository.save(settings);
        } catch (BookingException e) {
            throw e;
        } catch (Exception e) {
            throw new BookingException("Profile image upload failed", HttpStatus.INTERNAL_SERVER_ERROR);
        }
        return getSettings(partner);
    }

    private PartnerSettings getOrCreateSettings(Partner partner) {
        return settingsRepository.findByPartnerIdAndDeletedFalse(partner.getId())
                .orElseGet(() -> {
                    PartnerSettings s = PartnerSettings.builder().partner(partner).build();
                    return settingsRepository.save(s);
                });
    }
}
