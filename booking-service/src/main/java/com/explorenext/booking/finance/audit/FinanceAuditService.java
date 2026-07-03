package com.explorenext.booking.finance.audit;

import com.explorenext.booking.finance.entity.FinanceAuditLog;
import com.explorenext.booking.finance.repository.FinanceAuditLogRepository;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Map;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class FinanceAuditService {
    private final FinanceAuditLogRepository repository;
    private final ObjectMapper objectMapper;

    @Transactional
    public void log(UUID actorId, String role, String action, String entityType, UUID entityId, Object details) {
        String json = null;
        if (details != null) {
            try {
                json = details instanceof String s ? s : objectMapper.writeValueAsString(details);
            } catch (JsonProcessingException ignored) {
                json = String.valueOf(details);
            }
        }
        repository.save(FinanceAuditLog.builder()
                .actorId(actorId)
                .actorRole(role)
                .action(action)
                .entityType(entityType)
                .entityId(entityId)
                .detailsJson(json)
                .build());
    }

    @Transactional
    public void log(UUID actorId, String role, String action, String entityType, UUID entityId, Map<String, ?> details) {
        log(actorId, role, action, entityType, entityId, (Object) details);
    }
}
