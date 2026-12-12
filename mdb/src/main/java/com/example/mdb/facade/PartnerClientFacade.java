package com.example.mdb.facade;

import com.example.mdb.domain.PartnerClientBO;
import com.example.mdb.error.ErrorNotFoundException;
import com.example.mdb.error.ResultException;
import com.example.mdb.service.PartnerClientService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;

@Component
@RequiredArgsConstructor
public class PartnerClientFacade {

    private final PartnerClientService partnerClientService;

    public Optional<PartnerClientBO> getPartnerClient(String clientId) {
        return partnerClientService.findByClientId(clientId);
    }

    public List<PartnerClientBO> listPartnerClients() {
        return partnerClientService.listPartnerClients();
    }

    public PartnerClientBO getPartnerClient(PartnerClientBO input) throws ResultException, ErrorNotFoundException {
        return partnerClientService.getPartnerClient(input);
    }

    public PartnerClientBO createPartnerClient(PartnerClientBO input) throws ResultException {
        return partnerClientService.createPartnerClient(input);
    }

    public PartnerClientBO updatePartnerClient(PartnerClientBO input) throws ResultException, ErrorNotFoundException {
        return partnerClientService.updatePartnerClient(input);
    }

    public void deletePartnerClient(PartnerClientBO input) throws ResultException, ErrorNotFoundException {
        partnerClientService.deletePartnerClient(input);
    }
}
