package com.explorenext.booking.service;

import com.cloudinary.Cloudinary;
import com.cloudinary.utils.ObjectUtils;
import com.explorenext.booking.config.AppProperties;
import com.explorenext.booking.dto.request.CreateSupportTicketRequest;
import com.explorenext.booking.dto.request.PartnerPageRequest;
import com.explorenext.booking.dto.response.PageResponse;
import com.explorenext.booking.dto.response.SupportTicketResponse;
import com.explorenext.booking.entity.Partner;
import com.explorenext.booking.entity.SupportAttachment;
import com.explorenext.booking.entity.SupportMessage;
import com.explorenext.booking.entity.SupportTicket;
import com.explorenext.booking.enums.SupportTicketStatus;
import com.explorenext.booking.exception.BookingException;
import com.explorenext.booking.repository.SupportAttachmentRepository;
import com.explorenext.booking.repository.SupportMessageRepository;
import com.explorenext.booking.repository.SupportTicketRepository;
import com.explorenext.booking.security.SecurityUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.util.Map;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class PartnerSupportService {
    private final SupportTicketRepository ticketRepository;
    private final SupportMessageRepository messageRepository;
    private final SupportAttachmentRepository attachmentRepository;
    private final BookingMapper mapper;
    private final AppProperties props;

    @Transactional
    public SupportTicketResponse createTicket(Partner partner, CreateSupportTicketRequest req,
                                              MultipartFile[] attachments) {
        SupportTicket ticket = SupportTicket.builder()
                .partner(partner)
                .subject(req.getSubject().trim())
                .category(req.getCategory())
                .priority(req.getPriority() != null ? req.getPriority()
                        : com.explorenext.booking.enums.SupportTicketPriority.MEDIUM)
                .status(SupportTicketStatus.OPEN)
                .build();
        SupportMessage message = SupportMessage.builder()
                .ticket(ticket)
                .senderId(SecurityUtils.currentUserId())
                .content(req.getMessage().trim())
                .build();
        ticket.getMessages().add(message);
        ticket = ticketRepository.save(ticket);

        if (attachments != null) {
            for (MultipartFile file : attachments) {
                if (file != null && !file.isEmpty()) {
                    validateFile(file);
                    SupportAttachment att = uploadAttachment(ticket, null, file);
                    ticket.getAttachments().add(att);
                }
            }
            ticketRepository.save(ticket);
        }
        return mapper.toSupportTicket(ticket);
    }

    @Transactional(readOnly = true)
    public PageResponse<SupportTicketResponse> listTickets(Partner partner, PartnerPageRequest req) {
        var page = ticketRepository.findByPartnerIdAndDeletedFalseOrderByCreatedAtDesc(
                partner.getId(), req.toPageable());
        return PageResponse.from(page.map(mapper::toSupportTicket));
    }

    @Transactional(readOnly = true)
    public SupportTicketResponse getTicket(Partner partner, UUID ticketId) {
        SupportTicket ticket = ticketRepository.findByIdAndPartnerIdAndDeletedFalse(ticketId, partner.getId())
                .orElseThrow(() -> new BookingException("Support ticket not found", HttpStatus.NOT_FOUND));
        return mapper.toSupportTicket(ticket);
    }

    private void validateFile(MultipartFile file) {
        if (file.getSize() > props.getUpload().getMaxFileSizeBytes()) {
            throw new BookingException("File exceeds maximum size", HttpStatus.BAD_REQUEST);
        }
        String contentType = file.getContentType();
        if (contentType == null || (!contentType.startsWith("image/") && !contentType.equals("application/pdf"))) {
            throw new BookingException("Only images and PDF files are allowed", HttpStatus.BAD_REQUEST);
        }
    }

    private SupportAttachment uploadAttachment(SupportTicket ticket, SupportMessage message, MultipartFile file) {
        try {
            Cloudinary cloudinary = new Cloudinary(Map.of(
                    "cloud_name", props.getCloudinary().getCloudName(),
                    "api_key", props.getCloudinary().getApiKey(),
                    "api_secret", props.getCloudinary().getApiSecret()));
            @SuppressWarnings("unchecked")
            Map<String, Object> result = cloudinary.uploader().upload(file.getBytes(),
                    ObjectUtils.asMap("folder", "explorenext/support/" + ticket.getId(), "resource_type", "auto"));
            SupportAttachment att = SupportAttachment.builder()
                    .ticket(ticket)
                    .message(message)
                    .fileUrl((String) result.get("secure_url"))
                    .fileName(file.getOriginalFilename() != null ? file.getOriginalFilename() : "attachment")
                    .contentType(file.getContentType())
                    .publicId((String) result.get("public_id"))
                    .build();
            return attachmentRepository.save(att);
        } catch (BookingException e) {
            throw e;
        } catch (Exception e) {
            throw new BookingException("Attachment upload failed", HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }
}
