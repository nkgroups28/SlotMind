package com.zycus.hackathon.controller;

import com.zycus.hackathon.domain.enums.AppointmentStatus;
import com.zycus.hackathon.dto.AppointmentResponse;
import com.zycus.hackathon.dto.CreateAppointmentRequest;
import com.zycus.hackathon.dto.SuggestionResponse;
import com.zycus.hackathon.service.AppointmentService;
import com.zycus.hackathon.service.ReschedulingAgentService;
import com.zycus.hackathon.service.RescheduleSuggestionService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/appointments")
public class AppointmentController {

    private final AppointmentService appointmentService;
    private final ReschedulingAgentService agentService;
    private final RescheduleSuggestionService suggestionService;

    public AppointmentController(
            AppointmentService appointmentService,
            ReschedulingAgentService agentService,
            RescheduleSuggestionService suggestionService) {
        this.appointmentService = appointmentService;
        this.agentService = agentService;
        this.suggestionService = suggestionService;
    }

    @PostMapping
    public ResponseEntity<AppointmentResponse> create(@Valid @RequestBody CreateAppointmentRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(appointmentService.create(request));
    }

    @GetMapping
    public List<AppointmentResponse> findAll(@RequestParam(required = false) AppointmentStatus status) {
        return appointmentService.findAll(status);
    }

    @PostMapping("/{id}/suggest")
    public ResponseEntity<Void> suggest(@PathVariable String id) {
        agentService.requestManualSuggestions(id);
        return ResponseEntity.accepted().build();
    }

    @GetMapping("/{id}/suggestions")
    public List<SuggestionResponse> findSuggestions(@PathVariable String id) {
        return suggestionService.findByAppointmentId(id);
    }
}
