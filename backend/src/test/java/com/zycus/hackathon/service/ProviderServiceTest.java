package com.zycus.hackathon.service;

import com.zycus.hackathon.domain.Provider;
import com.zycus.hackathon.domain.enums.ProviderStatus;
import com.zycus.hackathon.domain.enums.Specialty;
import com.zycus.hackathon.dto.ProviderStatusRequest;
import com.zycus.hackathon.repository.ProviderRepository;
import org.junit.jupiter.api.Test;
import org.springframework.context.ApplicationEventPublisher;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ProviderServiceTest {

    @Test
    void publishesOfflineTriggerWhenProviderGoesOffline() {
        ProviderRepository repository = mock(ProviderRepository.class);
        ApplicationEventPublisher publisher = mock(ApplicationEventPublisher.class);
        Provider provider = mock(Provider.class);
        when(repository.findByIdForUpdate("provider-1")).thenReturn(Optional.of(provider));
        when(provider.getId()).thenReturn("provider-1");
        when(provider.getName()).thenReturn("Provider One");
        when(provider.getSpecialty()).thenReturn(Specialty.GENERAL);
        when(provider.getStatus()).thenReturn(ProviderStatus.AVAILABLE, ProviderStatus.OFFLINE);

        ProviderService service = new ProviderService(repository, publisher);
        var response = service.updateStatus("provider-1", new ProviderStatusRequest(ProviderStatus.OFFLINE));

        assertEquals(ProviderStatus.OFFLINE, response.status());
        verify(provider).setStatus(ProviderStatus.OFFLINE);
        verify(publisher).publishEvent(new ProviderOfflineEvent("provider-1"));
    }
}
