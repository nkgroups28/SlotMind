package com.zycus.hackathon.service;

import com.zycus.hackathon.domain.Provider;
import com.zycus.hackathon.domain.Slot;
import com.zycus.hackathon.domain.enums.ProviderStatus;
import com.zycus.hackathon.domain.enums.SlotStatus;
import com.zycus.hackathon.dto.SlotStatusRequest;
import com.zycus.hackathon.repository.SlotRepository;
import org.junit.jupiter.api.Test;
import org.springframework.context.ApplicationEventPublisher;

import java.time.LocalDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class SlotServiceTest {

    @Test
    void publishesCancellationTriggerWhenSlotIsCancelled() {
        SlotRepository repository = mock(SlotRepository.class);
        ApplicationEventPublisher publisher = mock(ApplicationEventPublisher.class);
        Provider provider = mock(Provider.class);
        when(provider.getId()).thenReturn("provider-1");
        when(provider.getStatus()).thenReturn(ProviderStatus.AVAILABLE);
        Slot slot = mock(Slot.class);
        when(repository.findByIdForUpdate("slot-1")).thenReturn(Optional.of(slot));
        when(slot.getId()).thenReturn("slot-1");
        when(slot.getProvider()).thenReturn(provider);
        when(slot.getStartTime()).thenReturn(LocalDateTime.parse("2026-11-18T10:00:00"));
        when(slot.getDurationMinutes()).thenReturn(30);
        when(slot.getStatus()).thenReturn(SlotStatus.OPEN, SlotStatus.CANCELLED);

        SlotService service = new SlotService(repository, publisher);
        var response = service.updateStatus("slot-1", new SlotStatusRequest(SlotStatus.CANCELLED));

        assertEquals(SlotStatus.CANCELLED, response.status());
        verify(slot).setStatus(SlotStatus.CANCELLED);
        verify(publisher).publishEvent(new SlotCancelledEvent("slot-1"));
    }
}
