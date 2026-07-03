package com.explorenext.trip.ai.memory;

import com.explorenext.trip.ai.entity.AiPlannerMessage;
import com.explorenext.trip.ai.entity.AiPlannerSession;
import com.explorenext.trip.ai.enums.AiMessageRole;
import com.explorenext.trip.ai.repository.AiPlannerMessageRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class ConversationMemoryService {
    private final AiPlannerMessageRepository messageRepository;

    @Transactional
    public AiPlannerMessage saveUserMessage(AiPlannerSession session, String content) {
        return saveMessage(session, AiMessageRole.USER, content, null);
    }

    @Transactional
    public AiPlannerMessage saveAssistantMessage(AiPlannerSession session, String content, String metadataJson) {
        return saveMessage(session, AiMessageRole.ASSISTANT, content, metadataJson);
    }

    @Transactional
    public AiPlannerMessage saveSystemMessage(AiPlannerSession session, String content) {
        return saveMessage(session, AiMessageRole.SYSTEM, content, null);
    }

    @Transactional(readOnly = true)
    public List<AiPlannerMessage> getMessages(java.util.UUID sessionId) {
        return messageRepository.findBySession_IdAndDeletedFalseOrderByCreatedAtAsc(sessionId);
    }

    @Transactional(readOnly = true)
    public String buildContext(java.util.UUID sessionId, int maxMessages) {
        List<AiPlannerMessage> messages = getMessages(sessionId);
        int from = Math.max(0, messages.size() - maxMessages);
        return messages.subList(from, messages.size()).stream()
                .map(m -> m.getRole().name() + ": " + m.getContent())
                .collect(Collectors.joining("\n"));
    }

    private AiPlannerMessage saveMessage(AiPlannerSession session, AiMessageRole role, String content, String metadata) {
        AiPlannerMessage msg = AiPlannerMessage.builder()
                .session(session)
                .role(role)
                .content(content)
                .metadataJson(metadata)
                .build();
        session.getMessages().add(msg);
        return messageRepository.save(msg);
    }
}
