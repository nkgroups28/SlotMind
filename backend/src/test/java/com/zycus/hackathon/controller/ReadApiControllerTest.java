package com.zycus.hackathon.controller;

import com.zycus.hackathon.domain.enums.AppointmentStatus;
import com.zycus.hackathon.domain.enums.AppointmentType;
import com.zycus.hackathon.domain.enums.ProviderStatus;
import com.zycus.hackathon.domain.enums.SlotStatus;
import com.zycus.hackathon.domain.enums.Specialty;
import com.zycus.hackathon.domain.enums.SuggestionStatus;
import com.zycus.hackathon.domain.enums.TriggerReason;
import com.zycus.hackathon.dto.AppointmentResponse;
import com.zycus.hackathon.dto.ProviderResponse;
import com.zycus.hackathon.dto.SlotResponse;
import com.zycus.hackathon.dto.SuggestionResponse;
import com.zycus.hackathon.exception.ApiExceptionHandler;
import com.zycus.hackathon.exception.ResourceNotFoundException;
import com.zycus.hackathon.service.AppointmentService;
import com.zycus.hackathon.service.ProviderService;
import com.zycus.hackathon.service.RescheduleSuggestionService;
import com.zycus.hackathon.service.ReschedulingAgentService;
import com.zycus.hackathon.service.SlotService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDateTime;
import java.util.List;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest({
        ProviderController.class,
        SlotController.class,
        AppointmentController.class,
        RescheduleSuggestionController.class
})
@Import(ApiExceptionHandler.class)
class ReadApiControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ProviderService providerService;

    @MockitoBean
    private SlotService slotService;

    @MockitoBean
    private AppointmentService appointmentService;

    @MockitoBean
    private RescheduleSuggestionService suggestionService;

    @MockitoBean
    private ReschedulingAgentService agentService;

    @Test
    void listsProviders() throws Exception {
        when(providerService.findAll()).thenReturn(List.of(
                new ProviderResponse("provider-1", "Dr One", Specialty.GENERAL, ProviderStatus.AVAILABLE)));

        mockMvc.perform(get("/api/providers"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value("provider-1"))
                .andExpect(jsonPath("$[0].specialty").value("GENERAL"))
                .andExpect(jsonPath("$[0].status").value("AVAILABLE"));

        verify(providerService).findAll();
    }

    @Test
    void listsSlots() throws Exception {
        when(slotService.findAll()).thenReturn(List.of(new SlotResponse(
                "slot-1", "provider-1", LocalDateTime.parse("2026-11-18T10:00:00"), 30, SlotStatus.OPEN)));

        mockMvc.perform(get("/api/slots"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value("slot-1"))
                .andExpect(jsonPath("$[0].providerId").value("provider-1"))
                .andExpect(jsonPath("$[0].status").value("OPEN"));
    }

    @Test
    void listsAppointmentSuggestionsAcrossStatuses() throws Exception {
        when(suggestionService.findByAppointmentId("appointment-1")).thenReturn(List.of(
                new SuggestionResponse("suggestion-1", "appointment-1", "slot-2", null, 0.9,
                        "A nearby time is available.", SuggestionStatus.PENDING, TriggerReason.INITIAL)));

        mockMvc.perform(get("/api/appointments/appointment-1/suggestions"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value("suggestion-1"))
                .andExpect(jsonPath("$[0].appointmentId").value("appointment-1"))
                .andExpect(jsonPath("$[0].status").value("PENDING"))
                .andExpect(jsonPath("$[0].triggerReason").value("INITIAL"));
    }

    @Test
    void missingAppointmentSuggestionsReturnNotFound() throws Exception {
        when(suggestionService.findByAppointmentId("missing"))
                .thenThrow(new ResourceNotFoundException("Appointment not found: missing"));

        mockMvc.perform(get("/api/appointments/missing/suggestions"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.message").value("Appointment not found: missing"));
    }
}
