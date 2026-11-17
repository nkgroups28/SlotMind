package com.zycus.hackathon.dto;

import com.zycus.hackathon.domain.enums.AppointmentType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record CreateAppointmentRequest(
        @NotBlank String patientName,
        @NotNull AppointmentType appointmentType,
        @NotBlank String providerId,
        @NotBlank String slotId) {
}
