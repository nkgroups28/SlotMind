package com.zycus.hackathon.controller;

import com.zycus.hackathon.dto.SuggestionDecisionRequest;
import com.zycus.hackathon.dto.SuggestionResponse;
import com.zycus.hackathon.service.RescheduleSuggestionService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/suggestions")
public class RescheduleSuggestionController {

    private final RescheduleSuggestionService suggestionService;

    public RescheduleSuggestionController(RescheduleSuggestionService suggestionService) {
        this.suggestionService = suggestionService;
    }

    @PatchMapping("/{id}")
    public SuggestionResponse decide(
            @PathVariable String id,
            @Valid @RequestBody SuggestionDecisionRequest request) {
        return suggestionService.decide(id, request);
    }
}
