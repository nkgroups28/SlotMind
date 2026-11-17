package com.zycus.hackathon.service;

import com.zycus.hackathon.domain.Provider;
import com.zycus.hackathon.domain.enums.ProviderStatus;
import com.zycus.hackathon.dto.ProviderResponse;
import com.zycus.hackathon.dto.ProviderStatusRequest;
import com.zycus.hackathon.exception.ResourceNotFoundException;
import com.zycus.hackathon.repository.ProviderRepository;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class ProviderService {

    private final ProviderRepository providerRepository;
    private final ApplicationEventPublisher eventPublisher;

    public ProviderService(ProviderRepository providerRepository, ApplicationEventPublisher eventPublisher) {
        this.providerRepository = providerRepository;
        this.eventPublisher = eventPublisher;
    }

    @Transactional
    public ProviderResponse updateStatus(String providerId, ProviderStatusRequest request) {
        Provider provider = providerRepository.findByIdForUpdate(providerId)
                .orElseThrow(() -> new ResourceNotFoundException("Provider not found: " + providerId));
        ProviderStatus previousStatus = provider.getStatus();
        provider.setStatus(request.status());
        providerRepository.save(provider);
        if (request.status() == ProviderStatus.OFFLINE && previousStatus != ProviderStatus.OFFLINE) {
            eventPublisher.publishEvent(new ProviderOfflineEvent(providerId));
        }
        return new ProviderResponse(provider.getId(), provider.getName(), provider.getSpecialty(), provider.getStatus());
    }

    @Transactional(readOnly = true)
    public List<ProviderResponse> findAll() {
        return providerRepository.findAll().stream()
                .map(provider -> new ProviderResponse(
                        provider.getId(), provider.getName(), provider.getSpecialty(), provider.getStatus()))
                .toList();
    }
}
