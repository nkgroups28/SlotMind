package com.zycus.hackathon.dto;

import com.zycus.hackathon.domain.enums.SuggestionStatus;
import jakarta.validation.constraints.NotNull;

public record SuggestionDecisionRequest(@NotNull SuggestionStatus status) {
}
