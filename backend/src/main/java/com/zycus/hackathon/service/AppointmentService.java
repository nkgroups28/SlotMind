package com.zycus.hackathon.service;

import com.zycus.hackathon.domain.Appointment;
import com.zycus.hackathon.domain.Provider;
import com.zycus.hackathon.domain.Slot;
import com.zycus.hackathon.domain.enums.AppointmentStatus;
import com.zycus.hackathon.domain.enums.ProviderStatus;
import com.zycus.hackathon.domain.enums.SlotStatus;
import com.zycus.hackathon.dto.AppointmentResponse;
import com.zycus.hackathon.dto.CreateAppointmentRequest;
import com.zycus.hackathon.exception.ConflictException;
import com.zycus.hackathon.exception.ResourceNotFoundException;
import com.zycus.hackathon.repository.AppointmentRepository;
import com.zycus.hackathon.repository.ProviderRepository;
import com.zycus.hackathon.repository.SlotRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
public class AppointmentService {

    private final AppointmentRepository appointmentRepository;
    private final ProviderRepository providerRepository;
    private final SlotRepository slotRepository;

    public AppointmentService(
            AppointmentRepository appointmentRepository,
            ProviderRepository providerRepository,
            SlotRepository slotRepository) {
        this.appointmentRepository = appointmentRepository;
        this.providerRepository = providerRepository;
        this.slotRepository = slotRepository;
    }

    @Transactional
    public AppointmentResponse create(CreateAppointmentRequest request) {
        Provider provider = providerRepository.findByIdForUpdate(request.providerId())
                .orElseThrow(() -> new ResourceNotFoundException("Provider not found: " + request.providerId()));
        Slot slot = slotRepository.findByIdForUpdate(request.slotId())
                .orElseThrow(() -> new ResourceNotFoundException("Slot not found: " + request.slotId()));

        if (!slot.getProvider().getId().equals(provider.getId())) {
            throw new ConflictException("The selected slot does not belong to the selected provider");
        }
        if (provider.getStatus() == ProviderStatus.OFFLINE) {
            throw new ConflictException("Appointments cannot be booked with an offline provider");
        }
        if (slot.getStatus() != SlotStatus.OPEN) {
            throw new ConflictException("The selected slot is no longer available");
        }

        slot.setStatus(SlotStatus.BOOKED);
        Appointment appointment = new Appointment(
                UUID.randomUUID().toString(),
                request.patientName().trim(),
                request.appointmentType(),
                provider,
                slot,
                AppointmentStatus.CONFIRMED);
        slotRepository.save(slot);
        appointmentRepository.save(appointment);
        return toResponse(appointment);
    }

    @Transactional(readOnly = true)
    public List<AppointmentResponse> findAll(AppointmentStatus status) {
        List<Appointment> appointments = status == null
                ? appointmentRepository.findAll()
                : appointmentRepository.findAllByStatus(status);
        return appointments.stream().map(this::toResponse).toList();
    }

    private AppointmentResponse toResponse(Appointment appointment) {
        return new AppointmentResponse(
                appointment.getId(),
                appointment.getPatientName(),
                appointment.getAppointmentType(),
                appointment.getProvider().getId(),
                appointment.getProvider().getName(),
                appointment.getSlot().getId(),
                appointment.getSlot().getStartTime(),
                appointment.getStatus());
    }
}
