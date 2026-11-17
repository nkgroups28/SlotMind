package com.zycus.hackathon.scheduling;

import com.zycus.hackathon.domain.Appointment;
import com.zycus.hackathon.domain.Provider;
import com.zycus.hackathon.domain.Slot;
import com.zycus.hackathon.domain.enums.AppointmentType;
import com.zycus.hackathon.domain.enums.ProviderStatus;
import com.zycus.hackathon.domain.enums.SlotStatus;
import com.zycus.hackathon.domain.enums.Specialty;
import com.zycus.hackathon.domain.enums.TriggerReason;
import com.zycus.hackathon.service.GeminiService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class AiSchedulingStrategyTest {

    private GeminiService geminiService;
    private RuleBasedSchedulingStrategy ruleStrategy;
    private AiSchedulingStrategy strategy;
    private Provider originalProvider;
    private Provider alternateProvider;
    private Appointment appointment;
    private Slot originalSlot;
    private Slot alternateSlot;
    private SchedulingRecommendation fallbackRecommendation;

    @BeforeEach
    void setUp() {
        geminiService = mock(GeminiService.class);
        ruleStrategy = mock(RuleBasedSchedulingStrategy.class);
        strategy = new AiSchedulingStrategy(geminiService, ruleStrategy);
        originalProvider = provider("provider-1", Specialty.GENERAL, ProviderStatus.BUSY);
        alternateProvider = provider("provider-2", Specialty.GENERAL, ProviderStatus.AVAILABLE);
        appointment = appointment(originalProvider, AppointmentType.ROUTINE);
        originalSlot = slot("slot-1", originalProvider, SlotStatus.OPEN);
        alternateSlot = slot("slot-2", alternateProvider, SlotStatus.OPEN);
        fallbackRecommendation = new SchedulingRecommendation("fallback-slot", null, 0.9, "A nearby time is available.");
        when(ruleStrategy.recommend(any(), anyList(), anyList(), any())).thenReturn(List.of(fallbackRecommendation));
    }

    @Test
    void acceptsValidAiRecommendationAndHandlesJsonFence() {
        when(geminiService.generateResponse(any())).thenReturn("""
                ```json
                {"recommendations":[{"slotId":"slot-1","alternateProviderId":null,"confidence":0.92,"reasoning":"Your provider has an open time soon."}]}
                ```
                """);

        List<SchedulingRecommendation> result = recommend(List.of(originalSlot), List.of(originalProvider), TriggerReason.INITIAL);

        assertEquals(1, result.size());
        assertEquals("slot-1", result.get(0).recommendedSlotId());
        assertNull(result.get(0).alternateProviderId());
        assertEquals(0.92, result.get(0).confidence());
        verify(geminiService).generateResponse(org.mockito.ArgumentMatchers.argThat(prompt ->
                prompt.contains("\"appointmentType\":\"ROUTINE\"")
                        && prompt.contains("\"urgent\":false")
                        && prompt.contains("\"triggerReason\":\"INITIAL\"")
                        && prompt.contains("\"candidateSlots\"")));
    }

    @Test
    void fallsBackForUnknownSlotId() {
        when(geminiService.generateResponse(any())).thenReturn(response("unknown-slot", null, "0.8"));

        assertFallback(recommend(List.of(originalSlot), List.of(originalProvider), TriggerReason.INITIAL));
    }

    @Test
    void fallsBackForNonOpenSlot() {
        Slot booked = slot("slot-1", originalProvider, SlotStatus.BOOKED);
        when(geminiService.generateResponse(any())).thenReturn(response("slot-1", null, "0.8"));

        assertFallback(recommend(List.of(booked), List.of(originalProvider), TriggerReason.INITIAL));
    }

    @Test
    void fallsBackForOfflineProvider() {
        Provider offline = provider("provider-2", Specialty.GENERAL, ProviderStatus.OFFLINE);
        Slot offlineSlot = slot("slot-2", offline, SlotStatus.OPEN);
        when(geminiService.generateResponse(any())).thenReturn(response("slot-2", "provider-2", "0.8"));

        assertFallback(recommend(List.of(offlineSlot), List.of(originalProvider, offline), TriggerReason.PROVIDER_OFFLINE));
    }

    @Test
    void fallsBackForAlternateProviderWithMismatchedSpecialty() {
        Provider pediatric = provider("provider-2", Specialty.PEDIATRIC, ProviderStatus.AVAILABLE);
        Slot alternate = slot("slot-2", pediatric, SlotStatus.OPEN);
        when(geminiService.generateResponse(any())).thenReturn(response("slot-2", "provider-2", "0.8"));

        assertFallback(recommend(List.of(alternate), List.of(originalProvider, pediatric), TriggerReason.PROVIDER_OFFLINE));
    }

    @Test
    void fallsBackForInvalidConfidence() {
        when(geminiService.generateResponse(any())).thenReturn(response("slot-1", null, "1.01"));

        assertFallback(recommend(List.of(originalSlot), List.of(originalProvider), TriggerReason.INITIAL));
    }

    @Test
    void prioritizesSameProviderForCancelledSlotTrigger() {
        when(geminiService.generateResponse(any())).thenReturn("""
                {"recommendations":[
                  {"slotId":"slot-2","alternateProviderId":"provider-2","confidence":0.9,"reasoning":"An available specialist can see you."},
                  {"slotId":"slot-1","alternateProviderId":null,"confidence":0.8,"reasoning":"Your provider has another time."}
                ]}
                """);

        List<SchedulingRecommendation> result = recommend(
                List.of(originalSlot, alternateSlot),
                List.of(originalProvider, alternateProvider),
                TriggerReason.SLOT_CANCELLED);

        assertEquals(List.of("slot-1", "slot-2"),
                result.stream().map(SchedulingRecommendation::recommendedSlotId).toList());
    }

    @Test
    void fallsBackWhenGeminiThrows() {
        when(geminiService.generateResponse(any())).thenThrow(new IllegalStateException("Gemini unavailable"));

        assertFallback(recommend(List.of(originalSlot), List.of(originalProvider), TriggerReason.INITIAL));
    }

    @Test
    void fallsBackForMalformedJson() {
        when(geminiService.generateResponse(any())).thenReturn("{not-json");

        assertFallback(recommend(List.of(originalSlot), List.of(originalProvider), TriggerReason.INITIAL));
    }

    private List<SchedulingRecommendation> recommend(
            List<Slot> slots,
            List<Provider> providers,
            TriggerReason triggerReason) {
        return strategy.recommend(appointment, slots, providers, triggerReason);
    }

    private String response(String slotId, String alternateProviderId, String confidence) {
        String alternate = alternateProviderId == null ? "null" : "\"" + alternateProviderId + "\"";
        return """
                {"recommendations":[{"slotId":"%s","alternateProviderId":%s,"confidence":%s,"reasoning":"A suitable time is available for you."}]}
                """.formatted(slotId, alternate, confidence);
    }

    private void assertFallback(List<SchedulingRecommendation> result) {
        assertEquals(List.of(fallbackRecommendation), result);
        verify(ruleStrategy).recommend(eq(appointment), anyList(), anyList(), any());
    }

    private Provider provider(String id, Specialty specialty, ProviderStatus status) {
        Provider provider = mock(Provider.class);
        when(provider.getId()).thenReturn(id);
        when(provider.getName()).thenReturn("Provider " + id);
        when(provider.getSpecialty()).thenReturn(specialty);
        when(provider.getStatus()).thenReturn(status);
        return provider;
    }

    private Appointment appointment(Provider provider, AppointmentType type) {
        Appointment result = mock(Appointment.class);
        when(result.getId()).thenReturn("appointment-1");
        when(result.getProvider()).thenReturn(provider);
        when(result.getAppointmentType()).thenReturn(type);
        return result;
    }

    private Slot slot(String id, Provider provider, SlotStatus status) {
        Slot slot = mock(Slot.class);
        when(slot.getId()).thenReturn(id);
        when(slot.getProvider()).thenReturn(provider);
        when(slot.getStartTime()).thenReturn(LocalDateTime.parse("2026-11-18T10:00:00"));
        when(slot.getDurationMinutes()).thenReturn(30);
        when(slot.getStatus()).thenReturn(status);
        return slot;
    }
}
