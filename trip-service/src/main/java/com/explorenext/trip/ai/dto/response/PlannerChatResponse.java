package com.explorenext.trip.ai.dto.response;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class PlannerChatResponse {
    private String reply;
    private PlannerSessionResponse session;
}
