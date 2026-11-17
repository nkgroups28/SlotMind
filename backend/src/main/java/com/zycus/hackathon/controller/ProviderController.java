package com.zycus.hackathon.controller;

import com.zycus.hackathon.dto.ProviderResponse;
import com.zycus.hackathon.dto.ProviderStatusRequest;
import com.zycus.hackathon.service.ProviderService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/providers")
public class ProviderController {

    private final ProviderService providerService;

    public ProviderController(ProviderService providerService) {
        this.providerService = providerService;
    }

    @GetMapping
    public List<ProviderResponse> findAll() {
        return providerService.findAll();
    }

    @PatchMapping("/{id}/status")
    public ProviderResponse updateStatus(
            @PathVariable String id,
            @Valid @RequestBody ProviderStatusRequest request) {
        return providerService.updateStatus(id, request);
    }
}
