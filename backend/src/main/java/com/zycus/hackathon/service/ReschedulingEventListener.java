package com.zycus.hackathon.service;

import com.zycus.hackathon.domain.enums.TriggerReason;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

import java.util.List;

@Component
public class ReschedulingEventListener {

    private static final Logger logger = LoggerFactory.getLogger(ReschedulingEventListener.class);

    private final ReschedulingAgentService agentService;

    public ReschedulingEventListener(ReschedulingAgentService agentService) {
        this.agentService = agentService;
    }

    @Async("reschedulingExecutor")
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onProviderOffline(ProviderOfflineEvent event) {
        List<String> appointmentIds = agentService.findConfirmedAppointmentIdsForProvider(event.providerId());
        processAll(appointmentIds, TriggerReason.PROVIDER_OFFLINE);
    }

    @Async("reschedulingExecutor")
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onSlotCancelled(SlotCancelledEvent event) {
        agentService.findAppointmentIdForSlot(event.slotId())
                .filter(agentService::isConfirmed)
                .ifPresent(appointmentId -> processOne(appointmentId, TriggerReason.SLOT_CANCELLED));
    }

    @Async("reschedulingExecutor")
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onManualSuggestion(ManualSuggestionEvent event) {
        if (agentService.isConfirmed(event.appointmentId())) {
            processOne(event.appointmentId(), TriggerReason.INITIAL);
        }
    }

    private void processAll(List<String> appointmentIds, TriggerReason triggerReason) {
        for (String appointmentId : appointmentIds) {
            processOne(appointmentId, triggerReason);
        }
    }

    private void processOne(String appointmentId, TriggerReason triggerReason) {
        try {
            agentService.process(appointmentId, triggerReason);
        } catch (RuntimeException exception) {
            logger.error("Rescheduling failed for appointment {} with trigger {}", appointmentId, triggerReason, exception);
        }
    }
}
