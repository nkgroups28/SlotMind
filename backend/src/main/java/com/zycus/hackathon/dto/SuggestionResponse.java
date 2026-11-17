package com.zycus.hackathon.dto;

import com.zycus.hackathon.domain.enums.SuggestionStatus;
import com.zycus.hackathon.domain.enums.TriggerReason;

public record SuggestionResponse(
        String id,
        String appointmentId,
        String recommendedSlotId,
        String alternateProviderId,
        double confidence,
        String reasoning,
        SuggestionStatus status,
        TriggerReason triggerReason) {
}
