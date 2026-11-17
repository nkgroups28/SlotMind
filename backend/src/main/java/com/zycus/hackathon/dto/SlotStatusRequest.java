package com.zycus.hackathon.dto;

import com.zycus.hackathon.domain.enums.SlotStatus;
import jakarta.validation.constraints.NotNull;

public record SlotStatusRequest(@NotNull SlotStatus status) {
}
