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
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

@Component
public class DemoDataInitializer implements ApplicationRunner {

    private static final Logger logger = LoggerFactory.getLogger(DemoDataInitializer.class);

    private final ProviderRepository providerRepository;
    private final SlotRepository slotRepository;
    private final AppointmentRepository appointmentRepository;

    public DemoDataInitializer(
            ProviderRepository providerRepository,
            SlotRepository slotRepository,
            AppointmentRepository appointmentRepository) {
        this.providerRepository = providerRepository;
        this.slotRepository = slotRepository;
        this.appointmentRepository = appointmentRepository;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        int providersCreated = 0;
        int slotsCreated = 0;
        int appointmentsCreated = 0;
        int appointmentsSkipped = 0;
        Map<String, Provider> providers = new HashMap<>();
        Map<String, Slot> slots = new HashMap<>();

        ProviderSeed[] providerSeeds = {
                new ProviderSeed("PRV-001", "Sarah Chen", Specialty.GENERAL, ProviderStatus.BUSY),
                new ProviderSeed("PRV-002", "James Okonkwo", Specialty.SPECIALIST, ProviderStatus.AVAILABLE),
                new ProviderSeed("PRV-003", "Priya Sharma", Specialty.PEDIATRIC, ProviderStatus.BUSY),
                new ProviderSeed("PRV-004", "Rahul Verma", Specialty.GENERAL, ProviderStatus.AVAILABLE),
                new ProviderSeed("PRV-005", "Ananya Iyer", Specialty.SPECIALIST, ProviderStatus.BUSY)
        };
        for (ProviderSeed seed : providerSeeds) {
            Optional<Provider> existing = providerRepository.findById(seed.id());
            if (existing.isPresent()) {
                providers.put(seed.id(), existing.get());
            } else {
                Provider provider = providerRepository.save(
                        new Provider(seed.id(), seed.name(), seed.specialty(), seed.status()));
                providers.put(seed.id(), provider);
                providersCreated++;
            }
        }

        LocalDateTime initializationTime = LocalDateTime.now();
        SlotSeed[] slotSeeds = {
                new SlotSeed("SLT-001", "PRV-001", 60, 30, SlotStatus.BOOKED),
                new SlotSeed("SLT-002", "PRV-001", 120, 30, SlotStatus.BOOKED),
                new SlotSeed("SLT-003", "PRV-003", 90, 45, SlotStatus.BOOKED),
                new SlotSeed("SLT-004", "PRV-002", 180, 30, SlotStatus.OPEN),
                new SlotSeed("SLT-005", "PRV-004", 150, 30, SlotStatus.OPEN),
                new SlotSeed("SLT-006", "PRV-005", 240, 60, SlotStatus.BOOKED),
                new SlotSeed("SLT-007", "PRV-004", 300, 30, SlotStatus.OPEN)
        };
        for (SlotSeed seed : slotSeeds) {
            Optional<Slot> existing = slotRepository.findById(seed.id());
            if (existing.isPresent()) {
                slots.put(seed.id(), existing.get());
            } else {
                Provider provider = providers.get(seed.providerId());
                Slot slot = slotRepository.save(new Slot(
                        seed.id(),
                        provider,
                        initializationTime.plusMinutes(seed.offsetMinutes()),
                        seed.durationMinutes(),
                        seed.status()));
                slots.put(seed.id(), slot);
                slotsCreated++;
            }
        }

        AppointmentSeed[] appointmentSeeds = {
                new AppointmentSeed("APT-001", "John Martinez", AppointmentType.ROUTINE, "PRV-001", "SLT-001"),
                new AppointmentSeed("APT-002", "Emily Watson", AppointmentType.FOLLOW_UP, "PRV-001", "SLT-002"),
                new AppointmentSeed("APT-003", "Aisha Patel", AppointmentType.URGENT, "PRV-003", "SLT-003"),
                new AppointmentSeed("APT-004", "Robert Kim", AppointmentType.ROUTINE, "PRV-005", "SLT-006")
        };
        for (AppointmentSeed seed : appointmentSeeds) {
            if (appointmentRepository.existsById(seed.id())) {
                continue;
            }

            Provider provider = providers.get(seed.providerId());
            Slot slot = slots.get(seed.slotId());
            if (!provider.getId().equals(slot.getProvider().getId())) {
                logger.warn("Skipping demo appointment {}: slot {} belongs to provider {}, not {}",
                        seed.id(), slot.getId(), slot.getProvider().getId(), provider.getId());
                appointmentsSkipped++;
                continue;
            }
            if (slot.getStatus() != SlotStatus.BOOKED) {
                logger.warn("Skipping demo appointment {}: slot {} has status {}, not BOOKED",
                        seed.id(), slot.getId(), slot.getStatus());
                appointmentsSkipped++;
                continue;
            }
            Optional<Appointment> existingSlotAppointment = appointmentRepository.findBySlot_Id(slot.getId());
            if (existingSlotAppointment.isPresent()) {
                logger.warn("Skipping demo appointment {}: slot {} is already assigned to appointment {}",
                        seed.id(), slot.getId(), existingSlotAppointment.get().getId());
                appointmentsSkipped++;
                continue;
            }

            appointmentRepository.save(new Appointment(
                    seed.id(),
                    seed.patientName(),
                    seed.appointmentType(),
                    provider,
                    slot,
                    AppointmentStatus.CONFIRMED));
            appointmentsCreated++;
        }

        logger.info("SlotMind demo data initialization complete: {} providers, {} slots, {} appointments created; "
                        + "{} appointments skipped due to conflicts",
                providersCreated, slotsCreated, appointmentsCreated, appointmentsSkipped);
    }

    private record ProviderSeed(String id, String name, Specialty specialty, ProviderStatus status) {
    }

    private record SlotSeed(
            String id, String providerId, long offsetMinutes, int durationMinutes, SlotStatus status) {
    }

    private record AppointmentSeed(
            String id, String patientName, AppointmentType appointmentType, String providerId, String slotId) {
    }
}
