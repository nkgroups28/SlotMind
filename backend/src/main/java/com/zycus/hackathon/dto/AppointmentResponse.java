package com.zycus.hackathon.dto;

import com.zycus.hackathon.domain.enums.AppointmentStatus;
import com.zycus.hackathon.domain.enums.AppointmentType;

import java.time.LocalDateTime;

public record AppointmentResponse(
        String id,
        String patientName,
        AppointmentType appointmentType,
        String providerId,
        String providerName,
        String slotId,
        LocalDateTime startTime,
        AppointmentStatus status) {
}
