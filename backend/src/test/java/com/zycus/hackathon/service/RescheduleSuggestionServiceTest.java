package com.zycus.hackathon.service;

import com.zycus.hackathon.domain.Appointment;
import com.zycus.hackathon.domain.Provider;
import com.zycus.hackathon.domain.RescheduleSuggestion;
import com.zycus.hackathon.domain.Slot;
import com.zycus.hackathon.domain.enums.AppointmentStatus;
import com.zycus.hackathon.domain.enums.ProviderStatus;
import com.zycus.hackathon.domain.enums.SlotStatus;
import com.zycus.hackathon.domain.enums.SuggestionStatus;
import com.zycus.hackathon.domain.enums.Specialty;
import com.zycus.hackathon.domain.enums.TriggerReason;
import com.zycus.hackathon.dto.SuggestionDecisionRequest;
import com.zycus.hackathon.exception.ConflictException;
import com.zycus.hackathon.repository.AppointmentRepository;
import com.zycus.hackathon.repository.ProviderRepository;
import com.zycus.hackathon.repository.RescheduleSuggestionRepository;
import com.zycus.hackathon.repository.SlotRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class RescheduleSuggestionServiceTest {

    private final SuggestionStatus[] suggestionStatus = {SuggestionStatus.PENDING};
    private RescheduleSuggestionRepository suggestionRepository;
    private AppointmentRepository appointmentRepository;
    private ProviderRepository providerRepository;
    private SlotRepository slotRepository;
    private RescheduleSuggestionService service;
    private RescheduleSuggestion suggestion;
    private Appointment appointment;
    private Provider provider;
    private Slot oldSlot;
    private Slot newSlot;

    @BeforeEach
    void setUp() {
        suggestionRepository = mock(RescheduleSuggestionRepository.class);
        appointmentRepository = mock(AppointmentRepository.class);
        providerRepository = mock(ProviderRepository.class);
        slotRepository = mock(SlotRepository.class);
        service = new RescheduleSuggestionService(
                suggestionRepository, appointmentRepository, providerRepository, slotRepository);

        provider = mock(Provider.class);
        when(provider.getId()).thenReturn("provider-1");
        when(provider.getStatus()).thenReturn(ProviderStatus.AVAILABLE);
        when(provider.getSpecialty()).thenReturn(Specialty.GENERAL);
        appointment = mock(Appointment.class);
        when(appointment.getId()).thenReturn("appointment-1");
        when(appointment.getStatus()).thenReturn(AppointmentStatus.CONFIRMED);
        when(appointment.getProvider()).thenReturn(provider);

        oldSlot = slot("old-slot", provider, SlotStatus.BOOKED);
        newSlot = slot("new-slot", provider, SlotStatus.OPEN);
        when(appointment.getSlot()).thenReturn(oldSlot);

        suggestion = mock(RescheduleSuggestion.class);
        when(suggestion.getId()).thenReturn("suggestion-1");
        suggestionStatus[0] = SuggestionStatus.PENDING;
        when(suggestion.getStatus()).thenAnswer(invocation -> suggestionStatus[0]);
        doAnswer(invocation -> {
            suggestionStatus[0] = invocation.getArgument(0);
            return null;
        }).when(suggestion).setStatus(any());
        when(suggestion.getAppointment()).thenReturn(appointment);
        when(suggestion.getRecommendedSlot()).thenReturn(newSlot);
        when(suggestion.getAlternateProvider()).thenReturn(null);
        when(suggestion.getConfidence()).thenReturn(0.9);
        when(suggestion.getReasoning()).thenReturn("Your provider has an open time.");
        when(suggestion.getTriggerReason()).thenReturn(TriggerReason.INITIAL);
        when(suggestionRepository.save(suggestion)).thenReturn(suggestion);
        when(suggestionRepository.findByIdForUpdate("suggestion-1")).thenReturn(Optional.of(suggestion));
        when(appointmentRepository.findByIdForUpdate("appointment-1")).thenReturn(Optional.of(appointment));
        when(slotRepository.findById("new-slot")).thenReturn(Optional.of(newSlot));
        when(providerRepository.findByIdForUpdate("provider-1")).thenReturn(Optional.of(provider));
        when(slotRepository.findByIdForUpdate("old-slot")).thenReturn(Optional.of(oldSlot));
        when(slotRepository.findByIdForUpdate("new-slot")).thenReturn(Optional.of(newSlot));
        when(appointmentRepository.existsBySlot_IdAndIdNot("new-slot", "appointment-1")).thenReturn(false);
    }

    @Test
    void acceptanceUpdatesAppointmentAndSlots() {
        var response = service.decide("suggestion-1", new SuggestionDecisionRequest(SuggestionStatus.ACCEPTED));

        assertEquals(SuggestionStatus.ACCEPTED, response.status());
        verify(appointment).setSlot(newSlot);
        verify(appointment).setProvider(provider);
        verify(appointment).setStatus(AppointmentStatus.RESCHEDULED);
        verify(oldSlot).setStatus(SlotStatus.OPEN);
        verify(newSlot).setStatus(SlotStatus.BOOKED);
        verify(suggestion).setStatus(SuggestionStatus.ACCEPTED);
        verify(appointmentRepository).saveAndFlush(appointment);
    }

    @Test
    void rejectionChangesOnlySuggestionStatus() {
        var response = service.decide("suggestion-1", new SuggestionDecisionRequest(SuggestionStatus.REJECTED));

        assertEquals(SuggestionStatus.REJECTED, response.status());
        verify(suggestion).setStatus(SuggestionStatus.REJECTED);
        verify(suggestionRepository).save(suggestion);
        verify(appointmentRepository, never()).findByIdForUpdate(anyString());
        verify(slotRepository, never()).save(oldSlot);
    }

    @Test
    void rejectsStaleSlotWithoutChangingAssignments() {
        when(newSlot.getStatus()).thenReturn(SlotStatus.CANCELLED);

        assertThrows(ConflictException.class, () -> service.decide(
                "suggestion-1", new SuggestionDecisionRequest(SuggestionStatus.ACCEPTED)));

        verify(appointmentRepository, never()).saveAndFlush(appointment);
        verify(suggestion, never()).setStatus(SuggestionStatus.ACCEPTED);
    }

    @Test
    void rejectsSlotAlreadyAssignedToAnotherAppointment() {
        when(appointmentRepository.existsBySlot_IdAndIdNot("new-slot", "appointment-1")).thenReturn(true);

        assertThrows(ConflictException.class, () -> service.decide(
                "suggestion-1", new SuggestionDecisionRequest(SuggestionStatus.ACCEPTED)));

        verify(appointmentRepository, never()).saveAndFlush(appointment);
        verify(suggestion, never()).setStatus(SuggestionStatus.ACCEPTED);
    }

    private Slot slot(String id, Provider slotProvider, SlotStatus status) {
        Slot slot = mock(Slot.class);
        when(slot.getId()).thenReturn(id);
        when(slot.getProvider()).thenReturn(slotProvider);
        when(slot.getStatus()).thenReturn(status);
        return slot;
    }
}
