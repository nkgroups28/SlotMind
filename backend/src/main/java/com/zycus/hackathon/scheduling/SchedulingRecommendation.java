package com.zycus.hackathon.scheduling;

public record SchedulingRecommendation(
        String recommendedSlotId,
        String alternateProviderId,
        double confidence,
        String reasoning) {
}
