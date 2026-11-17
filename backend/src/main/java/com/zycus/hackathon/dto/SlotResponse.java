package com.zycus.hackathon.dto;

import com.zycus.hackathon.domain.enums.SlotStatus;

import java.time.LocalDateTime;

public record SlotResponse(
        String id,
        String providerId,
        LocalDateTime startTime,
        Integer durationMinutes,
        SlotStatus status) {
}
