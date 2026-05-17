package com.explorenext.booking.service;

import com.cloudinary.Cloudinary;
import com.cloudinary.utils.ObjectUtils;
import com.explorenext.booking.config.AppProperties;
import com.explorenext.booking.entity.Partner;
import com.explorenext.booking.entity.PartnerDocument;
import com.explorenext.booking.enums.DocumentType;
import com.explorenext.booking.exception.BookingException;
import com.explorenext.booking.repository.PartnerDocumentRepository;
import com.explorenext.booking.repository.PartnerRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.util.Map;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class CloudinaryDocumentService {
    private final AppProperties props;
    private final PartnerRepository partnerRepository;
    private final PartnerDocumentRepository documentRepository;

    @Transactional
    public PartnerDocument upload(UUID partnerId, UUID userId, MultipartFile file, DocumentType type) {
        Partner partner = partnerRepository.findById(partnerId)
                .filter(p -> !p.isDeleted())
                .orElseThrow(() -> new BookingException("Partner not found", HttpStatus.NOT_FOUND));
        if (!partner.getUserId().equals(userId)) {
            throw new BookingException("Not authorized for this partner", HttpStatus.FORBIDDEN);
        }
        validate(file);
        try {
            Cloudinary cloudinary = new Cloudinary(Map.of(
                    "cloud_name", props.getCloudinary().getCloudName(),
                    "api_key", props.getCloudinary().getApiKey(),
                    "api_secret", props.getCloudinary().getApiSecret()));
            @SuppressWarnings("unchecked")
            Map<String, Object> result = cloudinary.uploader().upload(file.getBytes(),
                    ObjectUtils.asMap("folder", "explorenext/partners/" + partnerId, "resource_type", "auto"));
            PartnerDocument doc = PartnerDocument.builder()
                    .partner(partner)
                    .documentType(type)
                    .documentUrl((String) result.get("secure_url"))
                    .publicId((String) result.get("public_id"))
                    .build();
            partner.getDocuments().add(doc);
            return documentRepository.save(doc);
        } catch (BookingException e) {
            throw e;
        } catch (Exception e) {
            throw new BookingException("Document upload failed", HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    private void validate(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BookingException("File required", HttpStatus.BAD_REQUEST);
        }
        if (file.getSize() > props.getUpload().getMaxFileSizeBytes()) {
            throw new BookingException("File too large", HttpStatus.PAYLOAD_TOO_LARGE);
        }
    }
}
