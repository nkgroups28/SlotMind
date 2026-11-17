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
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class SuggestionPersistenceServiceTest {

    private AppointmentRepository appointmentRepository;
    private SlotRepository slotRepository;
    private ProviderRepository providerRepository;
    private RescheduleSuggestionRepository suggestionRepository;
    private SuggestionPersistenceService service;
    private Appointment appointment;
    private Provider provider;
    private Slot slot;

    @BeforeEach
    void setUp() {
        appointmentRepository = mock(AppointmentRepository.class);
        slotRepository = mock(SlotRepository.class);
        providerRepository = mock(ProviderRepository.class);
        suggestionRepository = mock(RescheduleSuggestionRepository.class);
        service = new SuggestionPersistenceService(
                appointmentRepository, slotRepository, providerRepository, suggestionRepository);

        provider = mock(Provider.class);
        when(provider.getId()).thenReturn("provider-1");
        when(provider.getStatus()).thenReturn(ProviderStatus.AVAILABLE);
        appointment = mock(Appointment.class);
        when(appointment.getId()).thenReturn("appointment-1");
        when(appointment.getStatus()).thenReturn(AppointmentStatus.CONFIRMED);
        when(appointment.getProvider()).thenReturn(provider);
        slot = mock(Slot.class);
        when(slot.getId()).thenReturn("slot-1");
        when(slot.getStatus()).thenReturn(SlotStatus.OPEN);
        when(slot.getProvider()).thenReturn(provider);
        when(appointmentRepository.findByIdForUpdate("appointment-1")).thenReturn(Optional.of(appointment));
        when(suggestionRepository.existsByAppointment_IdAndTriggerReasonAndStatus(
                "appointment-1", TriggerReason.INITIAL, SuggestionStatus.PENDING)).thenReturn(false);
        when(slotRepository.findByIdForUpdate("slot-1")).thenReturn(Optional.of(slot));
        when(providerRepository.findById("provider-1")).thenReturn(Optional.of(provider));
    }

    @Test
    void persistsOnlyTopRecommendationAsPending() {
        service.persistTopRecommendation(
                "appointment-1",
                TriggerReason.INITIAL,
                List.of(
                        new SchedulingRecommendation("slot-1", null, 0.9, "A nearby time is open."),
                        new SchedulingRecommendation("slot-2", null, 0.8, "Another time is available.")));

        verify(suggestionRepository).save(any(RescheduleSuggestion.class));
        verify(slotRepository).findByIdForUpdate("slot-1");
        verify(slotRepository, never()).findByIdForUpdate("slot-2");
    }

    @Test
    void skipsPersistenceWhenPendingSuggestionAlreadyExists() {
        when(suggestionRepository.existsByAppointment_IdAndTriggerReasonAndStatus(
                "appointment-1", TriggerReason.INITIAL, SuggestionStatus.PENDING)).thenReturn(true);

        service.persistTopRecommendation(
                "appointment-1",
                TriggerReason.INITIAL,
                List.of(new SchedulingRecommendation("slot-1", null, 0.9, "A nearby time is open.")));

        verify(suggestionRepository, never()).save(any());
        verify(slotRepository, never()).findByIdForUpdate(any());
    }
}
