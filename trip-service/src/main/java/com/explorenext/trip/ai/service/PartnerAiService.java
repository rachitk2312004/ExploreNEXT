package com.explorenext.trip.ai.service;

import com.explorenext.trip.ai.dto.response.ImpressionResponse;
import com.explorenext.trip.ai.entity.AiRecommendationImpression;
import com.explorenext.trip.ai.repository.AiRecommendationImpressionRepository;
import com.explorenext.trip.exception.TripException;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class PartnerAiService {
    private final AiRecommendationImpressionRepository impressionRepository;

    @Transactional(readOnly = true)
    public List<ImpressionResponse> getImpressions(UUID partnerId) {
        return impressionRepository.findByPartnerIdAndDeletedFalseOrderByCreatedAtDesc(partnerId)
                .stream()
                .map(PartnerAiService::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<ImpressionResponse> getConversions(UUID partnerId) {
        return impressionRepository.findConversionsByPartnerId(partnerId)
                .stream()
                .map(PartnerAiService::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public UUID resolvePartnerId(UUID partnerIdParam) {
        if (partnerIdParam == null) {
            throw new TripException("Partner id required", HttpStatus.BAD_REQUEST);
        }
        return partnerIdParam;
    }

    private static ImpressionResponse toResponse(AiRecommendationImpression imp) {
        return ImpressionResponse.builder()
                .id(imp.getId())
                .sessionId(imp.getSession().getId())
                .partnerId(imp.getPartnerId())
                .entityType(imp.getEntityType())
                .entityId(imp.getEntityId())
                .score(imp.getScore())
                .booked(imp.isBooked())
                .createdAt(imp.getCreatedAt())
                .build();
    }
}
