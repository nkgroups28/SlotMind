package com.zycus.hackathon.scheduling;

import com.zycus.hackathon.domain.Appointment;
import com.zycus.hackathon.domain.Provider;
import com.zycus.hackathon.domain.Slot;
import com.zycus.hackathon.repository.AppointmentRepository;
import com.zycus.hackathon.repository.ProviderRepository;
import com.zycus.hackathon.repository.SlotRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class SchedulingDataLoader {

    private final AppointmentRepository appointmentRepository;
    private final SlotRepository slotRepository;
    private final ProviderRepository providerRepository;

    public SchedulingDataLoader(
            AppointmentRepository appointmentRepository,
            SlotRepository slotRepository,
            ProviderRepository providerRepository) {
        this.appointmentRepository = appointmentRepository;
        this.slotRepository = slotRepository;
        this.providerRepository = providerRepository;
    }

    @Transactional(readOnly = true)
    public SchedulingCandidates load(String appointmentId) {
        Appointment appointment = appointmentRepository.findById(appointmentId)
                .orElseThrow(() -> new IllegalArgumentException("Appointment not found: " + appointmentId));
        List<Slot> slots = slotRepository.findAll();
        List<Provider> providers = providerRepository.findAll();

        initialize(appointment);
        slots.forEach(this::initialize);
        providers.forEach(this::initialize);
        return new SchedulingCandidates(appointment, slots, providers);
    }

    private void initialize(Appointment appointment) {
        appointment.getId();
        appointment.getAppointmentType();
        initialize(appointment.getProvider());
    }

    private void initialize(Slot slot) {
        slot.getId();
        slot.getStartTime();
        slot.getDurationMinutes();
        slot.getStatus();
        initialize(slot.getProvider());
    }

    private void initialize(Provider provider) {
        provider.getId();
        provider.getName();
        provider.getSpecialty();
        provider.getStatus();
    }

    public record SchedulingCandidates(Appointment appointment, List<Slot> slots, List<Provider> providers) {
    }
}
