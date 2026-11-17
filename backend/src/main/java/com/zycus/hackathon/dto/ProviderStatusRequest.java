package com.zycus.hackathon.dto;

import com.zycus.hackathon.domain.enums.ProviderStatus;
import jakarta.validation.constraints.NotNull;

public record ProviderStatusRequest(@NotNull ProviderStatus status) {
}
