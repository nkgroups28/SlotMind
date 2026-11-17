package com.zycus.hackathon.service;

import com.zycus.hackathon.domain.Appointment;
import com.zycus.hackathon.domain.Provider;
import com.zycus.hackathon.domain.RescheduleSuggestion;
import com.zycus.hackathon.domain.Slot;
import com.zycus.hackathon.domain.enums.AppointmentStatus;
import com.zycus.hackathon.domain.enums.AppointmentType;
import com.zycus.hackathon.domain.enums.ProviderStatus;
import com.zycus.hackathon.domain.enums.SlotStatus;
import com.zycus.hackathon.domain.enums.Specialty;
import com.zycus.hackathon.domain.enums.SuggestionStatus;
import com.zycus.hackathon.domain.enums.TriggerReason;
import com.zycus.hackathon.dto.SuggestionDecisionRequest;
import com.zycus.hackathon.repository.AppointmentRepository;
import com.zycus.hackathon.repository.ProviderRepository;
import com.zycus.hackathon.repository.RescheduleSuggestionRepository;
import com.zycus.hackathon.repository.SlotRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.LocalDateTime;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

@SpringBootTest
class RescheduleAcceptanceRollbackTest {

    @Autowired
    private AppointmentRepository appointmentRepository;

    @Autowired
    private ProviderRepository providerRepository;

    @Autowired
    private SlotRepository slotRepository;

    @Autowired
    private RescheduleSuggestionRepository realSuggestionRepository;

    @Autowired
    private PlatformTransactionManager transactionManager;

    private String providerId;
    private String oldSlotId;
    private String newSlotId;
    private String appointmentId;
    private String suggestionId;

    @Test
    void rollsBackAllAcceptanceChangesWhenSuggestionSaveFails() {
        providerId = UUID.randomUUID().toString();
        oldSlotId = UUID.randomUUID().toString();
        newSlotId = UUID.randomUUID().toString();
        appointmentId = UUID.randomUUID().toString();
        suggestionId = UUID.randomUUID().toString();

        Provider provider = new Provider(providerId, "Provider", Specialty.GENERAL, ProviderStatus.AVAILABLE);
        providerRepository.saveAndFlush(provider);

        Slot oldSlot = slot(oldSlotId, provider, SlotStatus.BOOKED);
        Slot newSlot = slot(newSlotId, provider, SlotStatus.OPEN);
        slotRepository.saveAndFlush(oldSlot);
        slotRepository.saveAndFlush(newSlot);

        Appointment appointment = new Appointment(
                appointmentId,
                "Patient",
                AppointmentType.ROUTINE,
                provider,
                oldSlot,
                AppointmentStatus.CONFIRMED);
        appointmentRepository.saveAndFlush(appointment);

        RescheduleSuggestion suggestion = new RescheduleSuggestion(
                suggestionId,
                appointment,
                newSlot,
                null,
                0.9,
                "Your provider has another time.",
                SuggestionStatus.PENDING,
                TriggerReason.INITIAL);
        realSuggestionRepository.saveAndFlush(suggestion);

        RescheduleSuggestionRepository failingSuggestionRepository = mock(RescheduleSuggestionRepository.class);
        when(failingSuggestionRepository.findByIdForUpdate(suggestionId))
                .thenAnswer(invocation -> realSuggestionRepository.findByIdForUpdate(suggestionId));
        when(failingSuggestionRepository.save(any(RescheduleSuggestion.class)))
                .thenThrow(new DataIntegrityViolationException("simulated persistence failure"));
        RescheduleSuggestionService service = new RescheduleSuggestionService(
                failingSuggestionRepository, appointmentRepository, providerRepository, slotRepository);

        assertThrows(DataIntegrityViolationException.class, () -> new TransactionTemplate(transactionManager)
                .execute(status -> service.decide(
                        suggestionId, new SuggestionDecisionRequest(SuggestionStatus.ACCEPTED))));

        Appointment persistedAppointment = appointmentRepository.findById(appointmentId).orElseThrow();
        assertEquals(oldSlotId, persistedAppointment.getSlot().getId());
        assertEquals(AppointmentStatus.CONFIRMED, persistedAppointment.getStatus());
        assertEquals(SlotStatus.BOOKED, slotRepository.findById(oldSlotId).orElseThrow().getStatus());
        assertEquals(SlotStatus.OPEN, slotRepository.findById(newSlotId).orElseThrow().getStatus());
        assertEquals(SuggestionStatus.PENDING,
                realSuggestionRepository.findById(suggestionId).orElseThrow().getStatus());
    }

    @AfterEach
    void cleanUp() {
        if (suggestionId == null) {
            return;
        }
        realSuggestionRepository.deleteById(suggestionId);
        appointmentRepository.deleteById(appointmentId);
        slotRepository.deleteById(oldSlotId);
        slotRepository.deleteById(newSlotId);
        providerRepository.deleteById(providerId);
    }

    private Slot slot(String id, Provider provider, SlotStatus status) {
        return new Slot(id, provider, LocalDateTime.parse("2026-11-18T10:00:00"), 30, status);
    }
}
