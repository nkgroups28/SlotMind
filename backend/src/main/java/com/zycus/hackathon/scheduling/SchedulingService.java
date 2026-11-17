package com.zycus.hackathon.scheduling;

import com.zycus.hackathon.domain.Appointment;
import com.zycus.hackathon.domain.enums.TriggerReason;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class SchedulingService {

    private final SchedulingDataLoader schedulingDataLoader;
    private final SchedulingStrategy schedulingStrategy;

    public SchedulingService(
            SchedulingDataLoader schedulingDataLoader,
            SchedulingStrategy schedulingStrategy) {
        this.schedulingDataLoader = schedulingDataLoader;
        this.schedulingStrategy = schedulingStrategy;
    }

    public List<SchedulingRecommendation> recommend(Appointment appointment, TriggerReason triggerReason) {
        return recommend(appointment.getId(), triggerReason);
    }

    public List<SchedulingRecommendation> recommend(String appointmentId, TriggerReason triggerReason) {
        SchedulingDataLoader.SchedulingCandidates candidates = schedulingDataLoader.load(appointmentId);
        return schedulingStrategy.recommend(
                candidates.appointment(),
                candidates.slots(),
                candidates.providers(),
                triggerReason);
    }
}
