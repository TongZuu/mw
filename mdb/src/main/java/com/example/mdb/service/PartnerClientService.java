package com.example.mdb.service;

import com.example.mdb.domain.PartnerClientBO;
import com.example.mdb.repositories.PartnerClientRepository;
import com.example.mdb.repositories.models.PartnerClientDO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

@Service
@RequiredArgsConstructor
public class PartnerClientService {

    private final PartnerClientRepository partnerClientRepository;

    @Transactional(readOnly = true)
    public Optional<PartnerClientBO> findByClientId(String clientId) {
        return partnerClientRepository.findWithDetailsByClientId(clientId).map(PartnerClientService::toBO);
    }

    private static PartnerClientBO toBO(PartnerClientDO partnerClientDO) {
        PartnerClientBO response = new PartnerClientBO();
        response.populateFromDO(partnerClientDO);
        return response;
    }
}
