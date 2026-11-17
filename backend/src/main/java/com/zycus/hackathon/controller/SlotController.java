package com.zycus.hackathon.controller;

import com.zycus.hackathon.dto.SlotResponse;
import com.zycus.hackathon.dto.SlotStatusRequest;
import com.zycus.hackathon.service.SlotService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/slots")
public class SlotController {

    private final SlotService slotService;

    public SlotController(SlotService slotService) {
        this.slotService = slotService;
    }

    @GetMapping
    public List<SlotResponse> findAll() {
        return slotService.findAll();
    }

    @PatchMapping("/{id}/status")
    public SlotResponse updateStatus(@PathVariable String id, @Valid @RequestBody SlotStatusRequest request) {
        return slotService.updateStatus(id, request);
    }
}
