package com.example.mclaim.controller;

import com.example.configuration.SecurityConfig;
import com.example.mclaim.domain.ClaimResBO;
import com.example.mclaim.facade.ClaimFacade;
import com.example.mclaim.intf.domain.PartnerClientResBO;
import com.example.mclaim.properties.PartnerProperties;
import com.example.mclaim.security.PartnerAuthEntryPoint;
import com.example.mclaim.security.PartnerContextHolder;
import com.example.mclaim.security.PartnerPermissionChecker;
import com.example.mclaim.service.PartnerClientCacheService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.util.Optional;
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** A partner that calls without a client_id (PA before it has one) through partner.default-client-id. */
@WebMvcTest(controllers = ClaimController.class, properties = {
        "partner.permission-check-enabled=true",
        "partner.default-client-id=pa-legacy",
        "partner.clients[pa-legacy].permissions=create-claim"
})
@Import({SecurityConfig.class, PartnerProperties.class, PartnerAuthEntryPoint.class, PartnerPermissionChecker.class})
class ClaimControllerDefaultPartnerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private PartnerClientCacheService partnerClientCacheService;

    @MockBean
    private ClaimFacade claimFacade;

    @Test
    void requestWithoutClientIdIsTheDefaultPartner() throws Exception {
        given(partnerClientCacheService.find("pa-legacy")).willReturn(Optional.of(PartnerClientResBO.builder()
                .clientId("pa-legacy").partnerCode("PA").active(true).build()));
        AtomicReference<String> clientIdSeenByFacade = new AtomicReference<>();
        given(claimFacade.createClaim(any())).willAnswer(call -> {
            clientIdSeenByFacade.set(PartnerContextHolder.currentClientId());
            return ClaimResBO.builder().status("RECEIVED").build();
        });

        mockMvc.perform(createClaim()).andExpect(status().isOk());
        assertThat(clientIdSeenByFacade.get()).isEqualTo("pa-legacy");
    }

    @Test
    void unknownClientIdStillGets401() throws Exception {
        given(partnerClientCacheService.find("unknown")).willReturn(Optional.empty());

        mockMvc.perform(createClaim().header("X-Client-Id", "unknown")).andExpect(status().isUnauthorized());
    }

    private static MockHttpServletRequestBuilder createClaim() {
        return post("/api/v1/claims").contentType(MediaType.APPLICATION_JSON).content("{\"policyNo\":\"P001\"}");
    }
}
