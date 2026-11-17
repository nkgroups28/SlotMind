package com.zycus.hackathon.scheduling;

import com.zycus.hackathon.domain.Appointment;
import com.zycus.hackathon.domain.Provider;
import com.zycus.hackathon.domain.Slot;
import com.zycus.hackathon.domain.enums.AppointmentType;
import com.zycus.hackathon.domain.enums.ProviderStatus;
import com.zycus.hackathon.domain.enums.SlotStatus;
import com.zycus.hackathon.domain.enums.TriggerReason;
import org.springframework.stereotype.Component;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;

@Component
public class RuleBasedSchedulingStrategy implements SchedulingStrategy {

    @Override
    public List<SchedulingRecommendation> recommend(
            Appointment appointment,
            List<Slot> availableSlots,
            List<Provider> availableProviders,
            TriggerReason triggerReason) {

        String originalProviderId = appointment.getProvider().getId();
        Map<String, Provider> providersById = availableProviders.stream()
                .filter(provider -> provider.getId() != null)
                .collect(Collectors.toMap(Provider::getId, Function.identity(), (first, ignored) -> first));
        boolean urgent = appointment.getAppointmentType() == AppointmentType.URGENT;

        Comparator<Slot> suitabilityOrder = Comparator
                .comparingInt((Slot slot) -> isSameProvider(slot, originalProviderId) ? 0 : 1)
                .thenComparing(Slot::getStartTime);
        if (urgent) {
            suitabilityOrder = Comparator.comparing(Slot::getStartTime)
                    .thenComparingInt(slot -> isSameProvider(slot, originalProviderId) ? 0 : 1);
        }

        return availableSlots.stream()
                .filter(slot -> slot.getStatus() == SlotStatus.OPEN)
                .filter(slot -> slot.getProvider() != null)
                .filter(slot -> slot.getStartTime() != null)
                .filter(slot -> isEligible(slot, originalProviderId, appointment, providersById))
                .sorted(suitabilityOrder)
                .map(slot -> toRecommendation(slot, originalProviderId, urgent, triggerReason))
                .toList();
    }

    private boolean isEligible(
            Slot slot,
            String originalProviderId,
            Appointment appointment,
            Map<String, Provider> providersById) {

        Provider slotProvider = slot.getProvider();
        String slotProviderId = slotProvider.getId();
        if (slotProviderId == null) {
            return false;
        }

        if (Objects.equals(slotProviderId, originalProviderId)) {
            return slotProvider.getStatus() != ProviderStatus.OFFLINE;
        }

        Provider listedProvider = providersById.get(slotProviderId);
        return listedProvider != null
                && listedProvider.getStatus() == ProviderStatus.AVAILABLE
                && listedProvider.getSpecialty() == appointment.getProvider().getSpecialty()
                && slotProvider.getStatus() != ProviderStatus.OFFLINE;
    }

    private SchedulingRecommendation toRecommendation(
            Slot slot,
            String originalProviderId,
            boolean urgent,
            TriggerReason triggerReason) {

        boolean sameProvider = isSameProvider(slot, originalProviderId);
        String alternateProviderId = sameProvider ? null : slot.getProvider().getId();
        String reasoning = sameProvider
                ? "Nearest open slot with the original provider."
                : "Open slot with an available provider matching the original provider's specialty.";
        if (urgent) {
            reasoning += " Earlier times are prioritized for urgent appointments.";
        }
        reasoning += " Trigger: " + triggerReason + ".";

        double confidence = sameProvider ? 0.95 : 0.8;
        if (urgent) {
            confidence = Math.min(1.0, confidence + 0.02);
        }
        return new SchedulingRecommendation(slot.getId(), alternateProviderId, confidence, reasoning);
    }

    private boolean isSameProvider(Slot slot, String originalProviderId) {
        return Objects.equals(slot.getProvider().getId(), originalProviderId);
    }
}
