package com.example.mclaim.service;

import com.example.mclaim.constant.BusinessType;
import com.example.mclaim.intf.PartnerCallbackClient;
import com.example.mclaim.intf.domain.CallbackReqBO;
import com.example.mclaim.intf.domain.PartnerClientResBO;
import com.example.mclaim.utilities.ApiKeyCipher;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.net.URI;

/**
 * Sends a callback to a partner, using the URL and api_key stored in mdb.
 * Call it when a business flow finishes, for example when a claim status changes:
 * {@code partnerCallbackService.sendCallback(clientId, BusinessType.CLAIM_STATUS, payload)}.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class PartnerCallbackService {

    private final PartnerClientCacheService partnerClientCacheService;
    private final PartnerCallbackClient partnerCallbackClient;
    private final ApiKeyCipher apiKeyCipher;

    public void sendCallback(String clientId, BusinessType businessType, CallbackReqBO payload) {
        PartnerClientResBO partner = partnerClientCacheService.find(clientId)
                .orElseThrow(() -> new IllegalStateException("No partner in mdb for client_id " + clientId));

        String callbackUrl = partner.getCallbackUrls() == null ? null : partner.getCallbackUrls().get(businessType.name());
        if (callbackUrl == null) {
            throw new IllegalStateException("No " + businessType + " callback URL for client_id " + clientId);
        }
        if (partner.getApiKeyEnc() == null) {
            throw new IllegalStateException("No api_key for client_id " + clientId);
        }

        log.info("Sending {} callback to client_id {}", businessType, clientId);
        partnerCallbackClient.sendCallback(URI.create(callbackUrl), apiKeyCipher.decrypt(partner.getApiKeyEnc()), payload);
    }
}
