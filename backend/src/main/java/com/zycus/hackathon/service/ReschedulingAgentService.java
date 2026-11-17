package com.zycus.hackathon.service;

import com.zycus.hackathon.domain.Appointment;
import com.zycus.hackathon.domain.enums.AppointmentStatus;
import com.zycus.hackathon.domain.enums.TriggerReason;
import com.zycus.hackathon.exception.ConflictException;
import com.zycus.hackathon.exception.ResourceNotFoundException;
import com.zycus.hackathon.repository.AppointmentRepository;
import com.zycus.hackathon.scheduling.SchedulingRecommendation;
import com.zycus.hackathon.scheduling.SchedulingService;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Service
public class ReschedulingAgentService {

    private final AppointmentRepository appointmentRepository;
    private final ApplicationEventPublisher eventPublisher;
    private final SchedulingService schedulingService;
    private final SuggestionPersistenceService suggestionPersistenceService;

    public ReschedulingAgentService(
            AppointmentRepository appointmentRepository,
            ApplicationEventPublisher eventPublisher,
            SchedulingService schedulingService,
            SuggestionPersistenceService suggestionPersistenceService) {
        this.appointmentRepository = appointmentRepository;
        this.eventPublisher = eventPublisher;
        this.schedulingService = schedulingService;
        this.suggestionPersistenceService = suggestionPersistenceService;
    }

    @Transactional
    public void requestManualSuggestions(String appointmentId) {
        Appointment appointment = appointmentRepository.findById(appointmentId)
                .orElseThrow(() -> new ResourceNotFoundException("Appointment not found: " + appointmentId));
        if (appointment.getStatus() != AppointmentStatus.CONFIRMED) {
            throw new ConflictException("Only confirmed appointments can be rescheduled");
        }
        eventPublisher.publishEvent(new ManualSuggestionEvent(appointmentId));
    }

    public void process(String appointmentId, TriggerReason triggerReason) {
        List<SchedulingRecommendation> recommendations = schedulingService.recommend(appointmentId, triggerReason);
        suggestionPersistenceService.persistTopRecommendation(appointmentId, triggerReason, recommendations);
    }

    public Optional<String> findAppointmentIdForSlot(String slotId) {
        return appointmentRepository.findBySlot_Id(slotId).map(Appointment::getId);
    }

    @Transactional(readOnly = true)
    public boolean isConfirmed(String appointmentId) {
        return appointmentRepository.findById(appointmentId)
                .map(appointment -> appointment.getStatus() == AppointmentStatus.CONFIRMED)
                .orElse(false);
    }

    public List<String> findConfirmedAppointmentIdsForProvider(String providerId) {
        return appointmentRepository.findIdsByProviderAndStatus(providerId, AppointmentStatus.CONFIRMED);
    }
}
