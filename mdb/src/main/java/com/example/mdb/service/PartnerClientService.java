package com.example.mdb.service;

import com.example.mdb.domain.PartnerClientResBO;
import com.example.mdb.repositories.PartnerClientRepository;
import com.example.mdb.repositories.models.PartnerClient;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class PartnerClientService {

    private final PartnerClientRepository partnerClientRepository;

    @Transactional(readOnly = true)
    public Optional<PartnerClientResBO> findByClientId(String clientId) {
        return partnerClientRepository.findWithDetailsByClientId(clientId).map(this::toResBO);
    }

    private PartnerClientResBO toResBO(PartnerClient entity) {
        return PartnerClientResBO.builder()
                .clientId(entity.getClientId())
                .partnerCode(entity.getPartnerCode())
                .apiKeyEnc(entity.getApiKeyEnc())
                .active(entity.isActive())
                .permissions(new HashSet<>(entity.getPermissions()))
                .callbackUrls(new HashMap<>(entity.getCallbackUrls()))
                .build();
    }
}
