package com.zycus.hackathon.config;

import com.zycus.hackathon.domain.Appointment;
import com.zycus.hackathon.domain.Provider;
import com.zycus.hackathon.domain.Slot;
import com.zycus.hackathon.domain.enums.AppointmentStatus;
import com.zycus.hackathon.domain.enums.AppointmentType;
import com.zycus.hackathon.domain.enums.ProviderStatus;
import com.zycus.hackathon.domain.enums.SlotStatus;
import com.zycus.hackathon.domain.enums.Specialty;
import com.zycus.hackathon.repository.AppointmentRepository;
import com.zycus.hackathon.repository.ProviderRepository;
import com.zycus.hackathon.repository.SlotRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.ApplicationArguments;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class DemoDataInitializerTest {

    private ProviderRepository providerRepository;
    private SlotRepository slotRepository;
    private AppointmentRepository appointmentRepository;
    private DemoDataInitializer initializer;
    private final Map<String, Provider> providers = new HashMap<>();
    private final Map<String, Slot> slots = new HashMap<>();
    private final Map<String, Appointment> appointments = new HashMap<>();

    @BeforeEach
    void setUp() {
        providers.clear();
        slots.clear();
        appointments.clear();
        providerRepository = mock(ProviderRepository.class);
        slotRepository = mock(SlotRepository.class);
        appointmentRepository = mock(AppointmentRepository.class);
        initializer = new DemoDataInitializer(providerRepository, slotRepository, appointmentRepository);

        when(providerRepository.findById(any())).thenAnswer(call -> Optional.ofNullable(providers.get(call.getArgument(0))));
        when(providerRepository.save(any(Provider.class))).thenAnswer(call -> {
            Provider provider = call.getArgument(0);
            providers.put(provider.getId(), provider);
            return provider;
        });
        when(slotRepository.findById(any())).thenAnswer(call -> Optional.ofNullable(slots.get(call.getArgument(0))));
        when(slotRepository.save(any(Slot.class))).thenAnswer(call -> {
            Slot slot = call.getArgument(0);
            slots.put(slot.getId(), slot);
            return slot;
        });
        when(appointmentRepository.existsById(any())).thenAnswer(call -> appointments.containsKey(call.getArgument(0)));
        when(appointmentRepository.findBySlot_Id(any())).thenAnswer(call -> appointments.values().stream()
                .filter(appointment -> appointment.getSlot().getId().equals(call.getArgument(0)))
                .findFirst());
        when(appointmentRepository.save(any(Appointment.class))).thenAnswer(call -> {
            Appointment appointment = call.getArgument(0);
            appointments.put(appointment.getId(), appointment);
            return appointment;
        });
    }

    @Test
    void createsExpectedDemoDatasetAndValidRelationships() {
        initializer.run(mock(ApplicationArguments.class));

        assertEquals(5, providers.size());
        assertEquals(7, slots.size());
        assertEquals(4, appointments.size());
        assertEquals("Sarah Chen", providers.get("PRV-001").getName());
        assertEquals(ProviderStatus.BUSY, providers.get("PRV-001").getStatus());
        assertEquals("James Okonkwo", providers.get("PRV-002").getName());
        assertEquals(Specialty.PEDIATRIC, providers.get("PRV-003").getSpecialty());
        assertEquals(SlotStatus.OPEN, slots.get("SLT-004").getStatus());
        assertEquals(45, slots.get("SLT-003").getDurationMinutes());
        assertEquals("PRV-004", slots.get("SLT-005").getProvider().getId());
        assertEquals("PRV-004", slots.get("SLT-007").getProvider().getId());
        assertEquals(SlotStatus.OPEN, slots.get("SLT-007").getStatus());
        assertEquals(30, slots.get("SLT-007").getDurationMinutes());
        assertEquals("John Martinez", appointments.get("APT-001").getPatientName());
        assertEquals(AppointmentType.FOLLOW_UP, appointments.get("APT-002").getAppointmentType());
        assertEquals(AppointmentStatus.CONFIRMED, appointments.get("APT-003").getStatus());
        assertEquals("PRV-003", appointments.get("APT-003").getProvider().getId());
        assertEquals("PRV-003", appointments.get("APT-003").getSlot().getProvider().getId());
        assertNotNull(slots.get("SLT-001").getStartTime());
    }

    @Test
    void runningInitializerTwiceDoesNotCreateDuplicates() {
        initializer.run(mock(ApplicationArguments.class));
        initializer.run(mock(ApplicationArguments.class));

        assertEquals(5, providers.size());
        assertEquals(7, slots.size());
        assertEquals(4, appointments.size());
        assertEquals(1, slots.keySet().stream().filter("SLT-007"::equals).count());
    }

    @Test
    void existingRecordsAndStatusesAreNotOverwritten() {
        Provider existingProvider = new Provider("PRV-001", "Existing Provider", Specialty.GENERAL,
                ProviderStatus.OFFLINE);
        providers.put(existingProvider.getId(), existingProvider);
        Slot existingSlot = new Slot(
                "SLT-001", existingProvider, java.time.LocalDateTime.parse("2026-01-01T10:00:00"),
                15, SlotStatus.CANCELLED);
        slots.put(existingSlot.getId(), existingSlot);
        Appointment existingAppointment = new Appointment(
                "APT-001", "Existing Patient", com.zycus.hackathon.domain.enums.AppointmentType.URGENT,
                existingProvider, existingSlot, AppointmentStatus.COMPLETED);
        appointments.put(existingAppointment.getId(), existingAppointment);

        initializer.run(mock(ApplicationArguments.class));

        assertEquals("Existing Provider", providers.get("PRV-001").getName());
        assertEquals(ProviderStatus.OFFLINE, providers.get("PRV-001").getStatus());
        assertEquals(SlotStatus.CANCELLED, slots.get("SLT-001").getStatus());
        assertEquals("Existing Patient", appointments.get("APT-001").getPatientName());
        assertEquals(AppointmentStatus.COMPLETED, appointments.get("APT-001").getStatus());
        assertEquals(5, providers.size());
        assertEquals(7, slots.size());
        assertEquals(4, appointments.size());
    }

    @Test
    void skipsSeedAppointmentWhenItsBookedSlotIsAlreadyAssigned() {
        Provider provider = new Provider("PRV-001", "Existing Provider", Specialty.GENERAL, ProviderStatus.BUSY);
        providers.put(provider.getId(), provider);
        Slot slot = new Slot("SLT-001", provider, java.time.LocalDateTime.now(), 30, SlotStatus.BOOKED);
        slots.put(slot.getId(), slot);
        Appointment existingAppointment = new Appointment(
                "OTHER-APT", "Existing Patient", AppointmentType.ROUTINE, provider, slot, AppointmentStatus.CONFIRMED);
        appointments.put(existingAppointment.getId(), existingAppointment);

        initializer.run(mock(ApplicationArguments.class));

        assertEquals(4, appointments.size());
        assertEquals("Existing Patient", appointments.get("OTHER-APT").getPatientName());
        org.junit.jupiter.api.Assertions.assertFalse(appointments.containsKey("APT-001"));
    }
}
