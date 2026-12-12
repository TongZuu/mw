package com.example.mdb.facade;

import com.example.mdb.domain.PartnerClientResBO;
import com.example.mdb.service.PartnerClientService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.Optional;

@Component
@RequiredArgsConstructor
public class PartnerClientFacade {

    private final PartnerClientService partnerClientService;

    public Optional<PartnerClientResBO> getPartnerClient(String clientId) {
        return partnerClientService.findByClientId(clientId);
    }
}
