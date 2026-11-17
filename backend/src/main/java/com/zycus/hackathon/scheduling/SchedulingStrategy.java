package com.zycus.hackathon.scheduling;

import com.zycus.hackathon.domain.Appointment;
import com.zycus.hackathon.domain.Provider;
import com.zycus.hackathon.domain.Slot;
import com.zycus.hackathon.domain.enums.TriggerReason;

import java.util.List;

public interface SchedulingStrategy {

    List<SchedulingRecommendation> recommend(
            Appointment appointment,
            List<Slot> availableSlots,
            List<Provider> availableProviders,
            TriggerReason triggerReason);
}
