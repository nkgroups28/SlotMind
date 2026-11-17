package com.zycus.hackathon.service;

import com.zycus.hackathon.domain.enums.TriggerReason;
import org.junit.jupiter.api.Test;
import org.springframework.scheduling.annotation.Async;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

import java.lang.reflect.Method;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ReschedulingEventListenerTest {

    @Test
    void dispatchesProviderOfflineForEveryConfirmedAppointment() {
        ReschedulingAgentService agent = mock(ReschedulingAgentService.class);
        when(agent.findConfirmedAppointmentIdsForProvider("provider-1")).thenReturn(List.of("a1", "a2"));
        ReschedulingEventListener listener = new ReschedulingEventListener(agent);

        listener.onProviderOffline(new ProviderOfflineEvent("provider-1"));

        verify(agent).process("a1", TriggerReason.PROVIDER_OFFLINE);
        verify(agent).process("a2", TriggerReason.PROVIDER_OFFLINE);
    }

    @Test
    void dispatchesCancelledSlotOnlyForConfirmedAppointment() {
        ReschedulingAgentService agent = mock(ReschedulingAgentService.class);
        when(agent.findAppointmentIdForSlot("slot-1")).thenReturn(Optional.of("appointment-1"));
        when(agent.isConfirmed("appointment-1")).thenReturn(true);
        ReschedulingEventListener listener = new ReschedulingEventListener(agent);

        listener.onSlotCancelled(new SlotCancelledEvent("slot-1"));

        verify(agent).process("appointment-1", TriggerReason.SLOT_CANCELLED);
    }

    @Test
    void dispatchesManualSuggestionWithInitialTrigger() {
        ReschedulingAgentService agent = mock(ReschedulingAgentService.class);
        when(agent.isConfirmed("appointment-1")).thenReturn(true);
        ReschedulingEventListener listener = new ReschedulingEventListener(agent);

        listener.onManualSuggestion(new ManualSuggestionEvent("appointment-1"));

        verify(agent).process("appointment-1", TriggerReason.INITIAL);
    }

    @Test
    void asyncListenersRunAfterCommitOnNamedExecutor() throws Exception {
        Method method = ReschedulingEventListener.class.getMethod(
                "onManualSuggestion", ManualSuggestionEvent.class);
        assertEquals("reschedulingExecutor", method.getAnnotation(Async.class).value());
        assertEquals(TransactionPhase.AFTER_COMMIT,
                method.getAnnotation(TransactionalEventListener.class).phase());
    }
}
