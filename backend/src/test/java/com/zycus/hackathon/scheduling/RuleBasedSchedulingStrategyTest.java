package com.zycus.hackathon.scheduling;

import com.zycus.hackathon.domain.Appointment;
import com.zycus.hackathon.domain.Provider;
import com.zycus.hackathon.domain.Slot;
import com.zycus.hackathon.domain.enums.AppointmentType;
import com.zycus.hackathon.domain.enums.ProviderStatus;
import com.zycus.hackathon.domain.enums.SlotStatus;
import com.zycus.hackathon.domain.enums.Specialty;
import com.zycus.hackathon.domain.enums.TriggerReason;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class RuleBasedSchedulingStrategyTest {

    private RuleBasedSchedulingStrategy strategy;
    private Provider originalProvider;
    private Provider alternateProvider;
    private Appointment appointment;

    @BeforeEach
    void setUp() {
        strategy = new RuleBasedSchedulingStrategy();
        originalProvider = provider("provider-1", Specialty.GENERAL, ProviderStatus.BUSY);
        alternateProvider = provider("provider-2", Specialty.GENERAL, ProviderStatus.AVAILABLE);
        appointment = appointment(originalProvider, AppointmentType.ROUTINE);
    }

    @Test
    void prefersNearestOpenSlotWithSameProvider() {
        Slot sameProviderLater = slot("same-later", originalProvider, LocalDateTime.parse("2026-11-18T11:00:00"), SlotStatus.OPEN);
        Slot sameProviderSooner = slot("same-sooner", originalProvider, LocalDateTime.parse("2026-11-18T10:00:00"), SlotStatus.OPEN);
        Slot alternateEarlier = slot("alternate", alternateProvider, LocalDateTime.parse("2026-11-18T09:00:00"), SlotStatus.OPEN);
        Slot booked = slot("booked", originalProvider, LocalDateTime.parse("2026-11-18T08:00:00"), SlotStatus.BOOKED);

        List<SchedulingRecommendation> recommendations = strategy.recommend(
                appointment,
                List.of(sameProviderLater, sameProviderSooner, alternateEarlier, booked),
                List.of(originalProvider, alternateProvider),
                TriggerReason.INITIAL);

        assertEquals(List.of("same-sooner", "same-later", "alternate"),
                recommendations.stream().map(SchedulingRecommendation::recommendedSlotId).toList());
        assertNull(recommendations.get(0).alternateProviderId());
    }

    @Test
    void recommendsNearestAvailableAlternateWithMatchingSpecialty() {
        Provider wrongSpecialty = provider("provider-3", Specialty.PEDIATRIC, ProviderStatus.AVAILABLE);
        Provider unavailable = provider("provider-4", Specialty.GENERAL, ProviderStatus.BUSY);
        Slot matchingLater = slot("matching-later", alternateProvider, LocalDateTime.parse("2026-11-18T11:00:00"), SlotStatus.OPEN);
        Slot matchingSooner = slot("matching-sooner", alternateProvider, LocalDateTime.parse("2026-11-18T10:00:00"), SlotStatus.OPEN);
        Slot wrongSpecialtySlot = slot("wrong-specialty", wrongSpecialty, LocalDateTime.parse("2026-11-18T08:00:00"), SlotStatus.OPEN);
        Slot unavailableSlot = slot("unavailable", unavailable, LocalDateTime.parse("2026-11-18T09:00:00"), SlotStatus.OPEN);

        List<SchedulingRecommendation> recommendations = strategy.recommend(
                appointment,
                List.of(matchingLater, matchingSooner, wrongSpecialtySlot, unavailableSlot),
                List.of(originalProvider, alternateProvider, wrongSpecialty, unavailable),
                TriggerReason.PROVIDER_OFFLINE);

        assertEquals(List.of("matching-sooner", "matching-later"),
                recommendations.stream().map(SchedulingRecommendation::recommendedSlotId).toList());
        assertEquals("provider-2", recommendations.get(0).alternateProviderId());
    }

    @Test
    void returnsNoRecommendationsWhenNoSlotsAreAvailable() {
        Slot cancelled = slot("cancelled", originalProvider, LocalDateTime.parse("2026-11-18T10:00:00"), SlotStatus.CANCELLED);
        Slot booked = slot("booked", alternateProvider, LocalDateTime.parse("2026-11-18T11:00:00"), SlotStatus.BOOKED);

        List<SchedulingRecommendation> recommendations = strategy.recommend(
                appointment,
                List.of(cancelled, booked),
                List.of(originalProvider, alternateProvider),
                TriggerReason.SLOT_CANCELLED);

        assertTrue(recommendations.isEmpty());
    }

    @Test
    void excludesSlotsFromOfflineProviders() {
        Provider offlineOriginal = provider("provider-1", Specialty.GENERAL, ProviderStatus.OFFLINE);
        Provider offlineAlternate = provider("provider-2", Specialty.GENERAL, ProviderStatus.OFFLINE);
        Appointment offlineAppointment = appointment(offlineOriginal, AppointmentType.ROUTINE);

        List<SchedulingRecommendation> recommendations = strategy.recommend(
                offlineAppointment,
                List.of(
                        slot("original-offline", offlineOriginal, LocalDateTime.parse("2026-11-18T10:00:00"), SlotStatus.OPEN),
                        slot("alternate-offline", offlineAlternate, LocalDateTime.parse("2026-11-18T11:00:00"), SlotStatus.OPEN)),
                List.of(offlineOriginal, offlineAlternate),
                TriggerReason.PROVIDER_OFFLINE);

        assertTrue(recommendations.isEmpty());
    }

    @Test
    void urgentAppointmentPrioritizesEarlierMatchingSlot() {
        Slot originalLater = slot("original-later", originalProvider, LocalDateTime.parse("2026-11-18T11:00:00"), SlotStatus.OPEN);
        Slot alternateEarlier = slot("alternate-earlier", alternateProvider, LocalDateTime.parse("2026-11-18T09:00:00"), SlotStatus.OPEN);
        List<Slot> slots = List.of(originalLater, alternateEarlier);
        List<Provider> providers = List.of(originalProvider, alternateProvider);

        List<SchedulingRecommendation> urgentRecommendations = strategy.recommend(
                appointment(originalProvider, AppointmentType.URGENT),
                slots,
                providers,
                TriggerReason.INITIAL);
        List<SchedulingRecommendation> routineRecommendations = strategy.recommend(
                appointment,
                slots,
                providers,
                TriggerReason.INITIAL);

        assertEquals("alternate-earlier", urgentRecommendations.get(0).recommendedSlotId());
        assertEquals("original-later", routineRecommendations.get(0).recommendedSlotId());
    }

    private Provider provider(String id, Specialty specialty, ProviderStatus status) {
        Provider provider = mock(Provider.class);
        when(provider.getId()).thenReturn(id);
        when(provider.getSpecialty()).thenReturn(specialty);
        when(provider.getStatus()).thenReturn(status);
        return provider;
    }

    private Appointment appointment(Provider provider, AppointmentType type) {
        Appointment result = mock(Appointment.class);
        when(result.getProvider()).thenReturn(provider);
        when(result.getAppointmentType()).thenReturn(type);
        return result;
    }

    private Slot slot(String id, Provider provider, LocalDateTime startTime, SlotStatus status) {
        Slot slot = mock(Slot.class);
        when(slot.getId()).thenReturn(id);
        when(slot.getProvider()).thenReturn(provider);
        when(slot.getStartTime()).thenReturn(startTime);
        when(slot.getStatus()).thenReturn(status);
        return slot;
    }
}
