package com.zycus.hackathon.domain;

import com.zycus.hackathon.domain.enums.SuggestionStatus;
import com.zycus.hackathon.domain.enums.TriggerReason;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

@Entity
@Table(name = "reschedule_suggestions")
public class RescheduleSuggestion {

    @Id
    @Column(nullable = false, updatable = false)
    private String id;

    @NotNull
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "appointment_id", nullable = false)
    private Appointment appointment;

    @NotNull
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "recommended_slot_id", nullable = false)
    private Slot recommendedSlot;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "alternate_provider_id")
    private Provider alternateProvider;

    @NotNull
    @DecimalMin("0.0")
    @DecimalMax("1.0")
    @Column(nullable = false)
    private Double confidence;

    @NotBlank
    @Column(nullable = false, columnDefinition = "text")
    private String reasoning;

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 32)
    private SuggestionStatus status;

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 32)
    private TriggerReason triggerReason;

    protected RescheduleSuggestion() {
    }

    public RescheduleSuggestion(
            String id,
            Appointment appointment,
            Slot recommendedSlot,
            Provider alternateProvider,
            Double confidence,
            String reasoning,
            SuggestionStatus status,
            TriggerReason triggerReason) {
        this.id = id;
        this.appointment = appointment;
        this.recommendedSlot = recommendedSlot;
        this.alternateProvider = alternateProvider;
        this.confidence = confidence;
        this.reasoning = reasoning;
        this.status = status;
        this.triggerReason = triggerReason;
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public Appointment getAppointment() {
        return appointment;
    }

    public void setAppointment(Appointment appointment) {
        this.appointment = appointment;
    }

    public Slot getRecommendedSlot() {
        return recommendedSlot;
    }

    public void setRecommendedSlot(Slot recommendedSlot) {
        this.recommendedSlot = recommendedSlot;
    }

    public Provider getAlternateProvider() {
        return alternateProvider;
    }

    public void setAlternateProvider(Provider alternateProvider) {
        this.alternateProvider = alternateProvider;
    }

    public Double getConfidence() {
        return confidence;
    }

    public void setConfidence(Double confidence) {
        this.confidence = confidence;
    }

    public String getReasoning() {
        return reasoning;
    }

    public void setReasoning(String reasoning) {
        this.reasoning = reasoning;
    }

    public SuggestionStatus getStatus() {
        return status;
    }

    public void setStatus(SuggestionStatus status) {
        this.status = status;
    }

    public TriggerReason getTriggerReason() {
        return triggerReason;
    }

    public void setTriggerReason(TriggerReason triggerReason) {
        this.triggerReason = triggerReason;
    }
}
