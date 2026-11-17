package com.zycus.hackathon.service;

import com.zycus.hackathon.domain.Appointment;
import com.zycus.hackathon.domain.Provider;
import com.zycus.hackathon.domain.RescheduleSuggestion;
import com.zycus.hackathon.domain.Slot;
import com.zycus.hackathon.domain.enums.AppointmentStatus;
import com.zycus.hackathon.domain.enums.ProviderStatus;
import com.zycus.hackathon.domain.enums.SlotStatus;
import com.zycus.hackathon.domain.enums.SuggestionStatus;
import com.zycus.hackathon.domain.enums.TriggerReason;
import com.zycus.hackathon.repository.AppointmentRepository;
import com.zycus.hackathon.repository.ProviderRepository;
import com.zycus.hackathon.repository.RescheduleSuggestionRepository;
import com.zycus.hackathon.repository.SlotRepository;
import com.zycus.hackathon.scheduling.SchedulingRecommendation;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
public class SuggestionPersistenceService {

    private final AppointmentRepository appointmentRepository;
    private final SlotRepository slotRepository;
    private final ProviderRepository providerRepository;
    private final RescheduleSuggestionRepository suggestionRepository;

    public SuggestionPersistenceService(
            AppointmentRepository appointmentRepository,
            SlotRepository slotRepository,
            ProviderRepository providerRepository,
            RescheduleSuggestionRepository suggestionRepository) {
        this.appointmentRepository = appointmentRepository;
        this.slotRepository = slotRepository;
        this.providerRepository = providerRepository;
        this.suggestionRepository = suggestionRepository;
    }

    @Transactional
    public void persistTopRecommendation(
            String appointmentId,
            TriggerReason triggerReason,
            List<SchedulingRecommendation> recommendations) {
        Appointment appointment = appointmentRepository.findByIdForUpdate(appointmentId)
                .orElse(null);
        if (appointment == null || appointment.getStatus() != AppointmentStatus.CONFIRMED
                || suggestionRepository.existsByAppointment_IdAndTriggerReasonAndStatus(
                        appointmentId, triggerReason, SuggestionStatus.PENDING)) {
            return;
        }

        for (SchedulingRecommendation recommendation : recommendations) {
            Slot slot = slotRepository.findByIdForUpdate(recommendation.recommendedSlotId())
                    .orElse(null);
            if (slot == null || slot.getStatus() != SlotStatus.OPEN || slot.getProvider() == null) {
                continue;
            }
            Provider provider = providerRepository.findById(slot.getProvider().getId()).orElse(null);
            if (provider == null || provider.getStatus() == ProviderStatus.OFFLINE) {
                continue;
            }
            boolean sameProvider = provider.getId().equals(appointment.getProvider().getId());
            if (!sameProvider && (recommendation.alternateProviderId() == null
                    || !provider.getId().equals(recommendation.alternateProviderId())
                    || provider.getStatus() != ProviderStatus.AVAILABLE
                    || provider.getSpecialty() != appointment.getProvider().getSpecialty())) {
                continue;
            }
            if (sameProvider && recommendation.alternateProviderId() != null) {
                continue;
            }

            RescheduleSuggestion suggestion = new RescheduleSuggestion(
                    UUID.randomUUID().toString(),
                    appointment,
                    slot,
                    sameProvider ? null : provider,
                    recommendation.confidence(),
                    recommendation.reasoning(),
                    SuggestionStatus.PENDING,
                    triggerReason);
            suggestionRepository.save(suggestion);
            return;
        }
    }
}
