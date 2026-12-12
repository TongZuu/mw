package com.example.mdb.facade;

import com.example.mdb.domain.PartnerClientBO;
import com.example.mdb.service.PartnerClientService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.Optional;

@Component
@RequiredArgsConstructor
public class PartnerClientFacade {

    private final PartnerClientService partnerClientService;

    public Optional<PartnerClientBO> getPartnerClient(String clientId) {
        return partnerClientService.findByClientId(clientId);
    }
}
