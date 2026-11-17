package com.zycus.hackathon.dto;

import com.zycus.hackathon.domain.enums.ProviderStatus;
import com.zycus.hackathon.domain.enums.Specialty;

public record ProviderResponse(String id, String name, Specialty specialty, ProviderStatus status) {
}
