package com.example.mclaim.service;

import com.example.mclaim.constant.BusinessType;
import com.example.mclaim.intf.PartnerCallbackClient;
import com.example.mclaim.intf.domain.CallbackReqBO;
import com.example.mclaim.intf.domain.PartnerClientResBO;
import com.example.mclaim.security.PartnerContextHolder;
import com.example.mclaim.utilities.ApiKeyCipher;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.net.URI;

/**
 * Sends a callback to a partner, using the URL and api_key stored in mdb.
 * <ul>
 *   <li>Inside the partner's request: {@code sendCallback(BusinessType.CLAIM_STATUS, payload)}.</li>
 *   <li>Anywhere else (scheduler, batch, event, @Async), where there is no partner on the thread:
 *       {@code sendCallback(clientId, BusinessType.CLAIM_STATUS, payload)}, with the clientId stored
 *       with the claim when it was created.</li>
 * </ul>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class PartnerCallbackService {

    private final PartnerClientCacheService partnerClientCacheService;
    private final PartnerCallbackClient partnerCallbackClient;
    private final ApiKeyCipher apiKeyCipher;

    /** To the partner of the current request. */
    public void sendCallback(BusinessType businessType, CallbackReqBO payload) {
        sendCallback(PartnerContextHolder.currentClientId(), businessType, payload);
    }

    /** To a given partner: for code that runs outside the partner's request. */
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
