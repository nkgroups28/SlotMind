package com.zycus.hackathon.service;

import com.zycus.hackathon.domain.Appointment;
import com.zycus.hackathon.domain.Provider;
import com.zycus.hackathon.domain.RescheduleSuggestion;
import com.zycus.hackathon.domain.Slot;
import com.zycus.hackathon.domain.enums.AppointmentStatus;
import com.zycus.hackathon.domain.enums.ProviderStatus;
import com.zycus.hackathon.domain.enums.SlotStatus;
import com.zycus.hackathon.domain.enums.SuggestionStatus;
import com.zycus.hackathon.dto.SuggestionDecisionRequest;
import com.zycus.hackathon.dto.SuggestionResponse;
import com.zycus.hackathon.exception.ConflictException;
import com.zycus.hackathon.exception.ResourceNotFoundException;
import com.zycus.hackathon.repository.AppointmentRepository;
import com.zycus.hackathon.repository.ProviderRepository;
import com.zycus.hackathon.repository.RescheduleSuggestionRepository;
import com.zycus.hackathon.repository.SlotRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.TreeSet;
import java.util.stream.Collectors;

@Service
public class RescheduleSuggestionService {

    private final RescheduleSuggestionRepository suggestionRepository;
    private final AppointmentRepository appointmentRepository;
    private final ProviderRepository providerRepository;
    private final SlotRepository slotRepository;

    public RescheduleSuggestionService(
            RescheduleSuggestionRepository suggestionRepository,
            AppointmentRepository appointmentRepository,
            ProviderRepository providerRepository,
            SlotRepository slotRepository) {
        this.suggestionRepository = suggestionRepository;
        this.appointmentRepository = appointmentRepository;
        this.providerRepository = providerRepository;
        this.slotRepository = slotRepository;
    }

    @Transactional
    public SuggestionResponse decide(String suggestionId, SuggestionDecisionRequest request) {
        if (request.status() != SuggestionStatus.ACCEPTED && request.status() != SuggestionStatus.REJECTED) {
            throw new ConflictException("Suggestion status must be ACCEPTED or REJECTED");
        }

        RescheduleSuggestion suggestion = suggestionRepository.findByIdForUpdate(suggestionId)
                .orElseThrow(() -> new ResourceNotFoundException("Suggestion not found: " + suggestionId));
        if (suggestion.getStatus() != SuggestionStatus.PENDING) {
            throw new ConflictException("Only pending suggestions can be decided");
        }
        if (request.status() == SuggestionStatus.REJECTED) {
            suggestion.setStatus(SuggestionStatus.REJECTED);
            return toResponse(suggestionRepository.save(suggestion));
        }

        Appointment appointment = appointmentRepository.findByIdForUpdate(suggestion.getAppointment().getId())
                .orElseThrow(() -> new ResourceNotFoundException("Appointment not found"));
        if (appointment.getStatus() != AppointmentStatus.CONFIRMED
                && appointment.getStatus() != AppointmentStatus.RESCHEDULE_PENDING) {
            throw new ConflictException("The appointment can no longer be rescheduled");
        }

        Slot initialTarget = slotRepository.findById(suggestion.getRecommendedSlot().getId())
                .orElseThrow(() -> new ResourceNotFoundException("Recommended slot not found"));
        String oldSlotId = appointment.getSlot().getId();
        String newSlotId = initialTarget.getId();
        if (oldSlotId.equals(newSlotId)) {
            throw new ConflictException("The recommendation points to the appointment's current slot");
        }

        String oldProviderId = appointment.getProvider().getId();
        String newProviderId = initialTarget.getProvider().getId();
        TreeSet<String> providerIds = new TreeSet<>(List.of(oldProviderId, newProviderId));
        Map<String, Provider> lockedProviders = providerIds.stream()
                .map(providerId -> providerRepository.findByIdForUpdate(providerId)
                        .orElseThrow(() -> new ResourceNotFoundException("Provider not found: " + providerId)))
                .collect(Collectors.toMap(Provider::getId, provider -> provider));

        TreeSet<String> slotIds = new TreeSet<>(List.of(oldSlotId, newSlotId));
        Map<String, Slot> lockedSlots = new java.util.LinkedHashMap<>();
        for (String slotId : slotIds) {
            Slot slot = slotRepository.findByIdForUpdate(slotId)
                    .orElseThrow(() -> new ResourceNotFoundException("Slot not found: " + slotId));
            lockedSlots.put(slotId, slot);
        }

        Slot oldSlot = lockedSlots.get(oldSlotId);
        Slot newSlot = lockedSlots.get(newSlotId);
        Provider oldProvider = lockedProviders.get(oldProviderId);
        Provider newProvider = lockedProviders.get(newProviderId);
        if (!newSlot.getProvider().getId().equals(newProviderId)
                || !oldSlot.getProvider().getId().equals(oldProviderId)) {
            throw new ConflictException("Provider and slot assignments are inconsistent");
        }
        if (newSlot.getStatus() != SlotStatus.OPEN
                || newProvider.getStatus() == ProviderStatus.OFFLINE
                || appointmentRepository.existsBySlot_IdAndIdNot(newSlotId, appointment.getId())) {
            throw new ConflictException("The recommended slot is no longer available");
        }
        if (suggestion.getAlternateProvider() == null) {
            if (!newProviderId.equals(oldProviderId)) {
                throw new ConflictException("Recommendation provider does not match the appointment provider");
            }
        } else if (!suggestion.getAlternateProvider().getId().equals(newProviderId)
                || newProvider.getStatus() != ProviderStatus.AVAILABLE
                || newProvider.getSpecialty() != oldProvider.getSpecialty()) {
            throw new ConflictException("The alternate provider is no longer eligible");
        }

        appointment.setProvider(newProvider);
        appointment.setSlot(newSlot);
        appointment.setStatus(AppointmentStatus.RESCHEDULED);
        if (oldSlot.getStatus() == SlotStatus.BOOKED) {
            oldSlot.setStatus(SlotStatus.OPEN);
        }
        newSlot.setStatus(SlotStatus.BOOKED);
        suggestion.setStatus(SuggestionStatus.ACCEPTED);

        slotRepository.save(oldSlot);
        slotRepository.save(newSlot);
        appointmentRepository.saveAndFlush(appointment);
        suggestionRepository.save(suggestion);
        return toResponse(suggestion);
    }

    @Transactional(readOnly = true)
    public List<SuggestionResponse> findByAppointmentId(String appointmentId) {
        if (!appointmentRepository.existsById(appointmentId)) {
            throw new ResourceNotFoundException("Appointment not found: " + appointmentId);
        }
        return suggestionRepository.findAllByAppointment_IdOrderByIdAsc(appointmentId).stream()
                .map(this::toResponse)
                .toList();
    }

    private SuggestionResponse toResponse(RescheduleSuggestion suggestion) {
        return new SuggestionResponse(
                suggestion.getId(),
                suggestion.getAppointment().getId(),
                suggestion.getRecommendedSlot().getId(),
                suggestion.getAlternateProvider() == null ? null : suggestion.getAlternateProvider().getId(),
                suggestion.getConfidence(),
                suggestion.getReasoning(),
                suggestion.getStatus(),
                suggestion.getTriggerReason());
    }
}
