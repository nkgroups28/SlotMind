package com.zycus.hackathon.service;

import com.zycus.hackathon.domain.Provider;
import com.zycus.hackathon.domain.Slot;
import com.zycus.hackathon.domain.enums.AppointmentType;
import com.zycus.hackathon.domain.enums.ProviderStatus;
import com.zycus.hackathon.domain.enums.SlotStatus;
import com.zycus.hackathon.domain.enums.Specialty;
import com.zycus.hackathon.dto.CreateAppointmentRequest;
import com.zycus.hackathon.exception.ConflictException;
import com.zycus.hackathon.repository.AppointmentRepository;
import com.zycus.hackathon.repository.ProviderRepository;
import com.zycus.hackathon.repository.SlotRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class AppointmentServiceTest {

    private AppointmentRepository appointmentRepository;
    private ProviderRepository providerRepository;
    private SlotRepository slotRepository;
    private AppointmentService service;
    private Provider provider;
    private Slot slot;

    @BeforeEach
    void setUp() {
        appointmentRepository = mock(AppointmentRepository.class);
        providerRepository = mock(ProviderRepository.class);
        slotRepository = mock(SlotRepository.class);
        service = new AppointmentService(appointmentRepository, providerRepository, slotRepository);
        provider = mock(Provider.class);
        when(provider.getId()).thenReturn("provider-1");
        when(provider.getName()).thenReturn("Provider One");
        when(provider.getStatus()).thenReturn(ProviderStatus.AVAILABLE);
        when(provider.getSpecialty()).thenReturn(Specialty.GENERAL);
        slot = mock(Slot.class);
        when(slot.getId()).thenReturn("slot-1");
        when(slot.getProvider()).thenReturn(provider);
        when(slot.getStatus()).thenReturn(SlotStatus.OPEN);
        when(slot.getStartTime()).thenReturn(LocalDateTime.parse("2026-11-18T10:00:00"));
        when(providerRepository.findByIdForUpdate("provider-1")).thenReturn(Optional.of(provider));
        when(slotRepository.findByIdForUpdate("slot-1")).thenReturn(Optional.of(slot));
        when(appointmentRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));
    }

    @Test
    void createsAppointmentAndBooksSlot() {
        var response = service.create(new CreateAppointmentRequest(
                "Patient One", AppointmentType.ROUTINE, "provider-1", "slot-1"));

        assertEquals("provider-1", response.providerId());
        assertEquals("slot-1", response.slotId());
        assertEquals("CONFIRMED", response.status().name());
        verify(slot).setStatus(SlotStatus.BOOKED);
        verify(slotRepository).save(slot);
        verify(appointmentRepository).save(any());
    }

    @Test
    void rejectsSlotThatBelongsToAnotherProvider() {
        Provider otherProvider = mock(Provider.class);
        when(otherProvider.getId()).thenReturn("provider-2");
        when(slot.getProvider()).thenReturn(otherProvider);

        assertThrows(ConflictException.class, () -> service.create(new CreateAppointmentRequest(
                "Patient One", AppointmentType.ROUTINE, "provider-1", "slot-1")));
    }

    @Test
    void rejectsSlotThatIsNoLongerOpen() {
        when(slot.getStatus()).thenReturn(SlotStatus.BOOKED);

        assertThrows(ConflictException.class, () -> service.create(new CreateAppointmentRequest(
                "Patient One", AppointmentType.URGENT, "provider-1", "slot-1")));
    }
}
