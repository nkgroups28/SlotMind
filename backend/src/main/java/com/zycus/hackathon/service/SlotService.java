package com.zycus.hackathon.service;

import com.zycus.hackathon.domain.Slot;
import com.zycus.hackathon.domain.enums.SlotStatus;
import com.zycus.hackathon.dto.SlotResponse;
import com.zycus.hackathon.dto.SlotStatusRequest;
import com.zycus.hackathon.exception.ConflictException;
import com.zycus.hackathon.exception.ResourceNotFoundException;
import com.zycus.hackathon.repository.SlotRepository;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class SlotService {

    private final SlotRepository slotRepository;
    private final ApplicationEventPublisher eventPublisher;

    public SlotService(SlotRepository slotRepository, ApplicationEventPublisher eventPublisher) {
        this.slotRepository = slotRepository;
        this.eventPublisher = eventPublisher;
    }

    @Transactional
    public SlotResponse updateStatus(String slotId, SlotStatusRequest request) {
        Slot slot = slotRepository.findByIdForUpdate(slotId)
                .orElseThrow(() -> new ResourceNotFoundException("Slot not found: " + slotId));
        SlotStatus previousStatus = slot.getStatus();
        if (previousStatus == SlotStatus.BOOKED && request.status() == SlotStatus.OPEN) {
            throw new ConflictException("A booked slot cannot be reopened directly");
        }
        slot.setStatus(request.status());
        slotRepository.save(slot);
        if (request.status() == SlotStatus.CANCELLED && previousStatus != SlotStatus.CANCELLED) {
            eventPublisher.publishEvent(new SlotCancelledEvent(slotId));
        }
        return new SlotResponse(
                slot.getId(), slot.getProvider().getId(), slot.getStartTime(), slot.getDurationMinutes(), slot.getStatus());
    }

    @Transactional(readOnly = true)
    public List<SlotResponse> findAll() {
        return slotRepository.findAll().stream()
                .map(slot -> new SlotResponse(
                        slot.getId(),
                        slot.getProvider().getId(),
                        slot.getStartTime(),
                        slot.getDurationMinutes(),
                        slot.getStatus()))
                .toList();
    }
}
