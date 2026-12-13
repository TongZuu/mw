package com.example.mclaim.service;

import com.example.mclaim.constant.BusinessType;
import com.example.mclaim.constant.PartnerCode;
import com.example.mclaim.security.PartnerAuthenticationToken;
import com.example.mclaim.security.PartnerContext;
import org.springframework.security.core.context.SecurityContextHolder;
import java.util.List;
import java.util.Set;
import com.example.mclaim.intf.PartnerCallbackClient;
import com.example.mclaim.intf.domain.CallbackReqBO;
import com.example.mclaim.intf.domain.PartnerClientResBO;
import com.example.mclaim.utilities.ApiKeyCipher;
import org.junit.jupiter.api.Test;

import java.net.URI;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

class PartnerCallbackServiceTest {

    private final PartnerClientCacheService cacheService = mock(PartnerClientCacheService.class);
    private final PartnerCallbackClient callbackClient = mock(PartnerCallbackClient.class);
    private final ApiKeyCipher apiKeyCipher = mock(ApiKeyCipher.class);
    private final PartnerCallbackService callbackService =
            new PartnerCallbackService(cacheService, callbackClient, apiKeyCipher);

    private final CallbackReqBO payload = CallbackReqBO.builder().claimNo("C001").status("APPROVED").build();

    @Test
    void sendsToPartnerUrlWithDecryptedKey() {
        given(cacheService.find("client-pa")).willReturn(Optional.of(partner(
                Map.of("CLAIM_STATUS", "https://pa.example.com/claim-status"))));
        given(apiKeyCipher.decrypt("encrypted")).willReturn("plain-key");

        callbackService.sendCallback("client-pa", BusinessType.CLAIM_STATUS, payload);

        verify(callbackClient).sendCallback(URI.create("https://pa.example.com/claim-status"), "plain-key", payload);
    }

    @Test
    void sendsToPartnerOfCurrentRequest() {
        SecurityContextHolder.getContext().setAuthentication(new PartnerAuthenticationToken(
                new PartnerContext("client-pa", PartnerCode.PA, Set.of()), List.of()));
        given(cacheService.find("client-pa")).willReturn(Optional.of(partner(
                Map.of("CLAIM_STATUS", "https://pa.example.com/claim-status"))));
        given(apiKeyCipher.decrypt("encrypted")).willReturn("plain-key");

        try {
            callbackService.sendCallback(BusinessType.CLAIM_STATUS, payload);
        } finally {
            SecurityContextHolder.clearContext();
        }

        verify(callbackClient).sendCallback(URI.create("https://pa.example.com/claim-status"), "plain-key", payload);
    }

    @Test
    void failsWhenPartnerHasNoUrlForThisFlow() {
        given(cacheService.find("client-pa")).willReturn(Optional.of(partner(Map.of())));

        assertThatThrownBy(() -> callbackService.sendCallback("client-pa", BusinessType.CLAIM_STATUS, payload))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("CLAIM_STATUS");
        verify(callbackClient, never()).sendCallback(any(), any(), any());
    }

    private static PartnerClientResBO partner(Map<String, String> callbackUrls) {
        return PartnerClientResBO.builder()
                .clientId("client-pa")
                .partnerCode("PA")
                .apiKeyEnc("encrypted")
                .active(true)
                .callbackUrls(callbackUrls)
                .build();
    }
}
