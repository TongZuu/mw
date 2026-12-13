package com.example.mclaim.controller;

import com.example.configuration.SecurityConfig;
import com.example.mclaim.constant.PartnerCode;
import com.example.mclaim.domain.ClaimResBO;
import com.example.mclaim.facade.ClaimFacade;
import com.example.mclaim.intf.domain.PartnerClientResBO;
import com.example.mclaim.properties.PartnerProperties;
import com.example.mclaim.security.PartnerAuthEntryPoint;
import com.example.mclaim.security.PartnerContext;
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
import java.util.Set;
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** The whole chain with the permission check on: filter → 401 entry point → @PreAuthorize → 403 handler → controller. */
@WebMvcTest(controllers = ClaimController.class, properties = "partner.permission-check-enabled=true")
@Import({SecurityConfig.class, PartnerProperties.class, PartnerAuthEntryPoint.class, PartnerPermissionChecker.class})
class ClaimControllerSecurityTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private PartnerClientCacheService partnerClientCacheService;

    @MockBean
    private ClaimFacade claimFacade;

    @Test
    void returns401WithoutClientId() throws Exception {
        mockMvc.perform(createClaim())
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));
    }

    @Test
    void returns401ForUnknownClient() throws Exception {
        given(partnerClientCacheService.find("unknown")).willReturn(Optional.empty());

        mockMvc.perform(createClaim().header("X-Client-Id", "unknown"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void returns401ForInactiveClient() throws Exception {
        given(partnerClientCacheService.find("client-pa"))
                .willReturn(Optional.of(partner("client-pa", "PA", false, Set.of("claim:create"))));

        mockMvc.perform(createClaim().header("X-Client-Id", "client-pa"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void returns403WithoutPermission() throws Exception {
        given(partnerClientCacheService.find("client-pa"))
                .willReturn(Optional.of(partner("client-pa", "PA", true, Set.of("policy:read"))));

        mockMvc.perform(createClaim().header("X-Client-Id", "client-pa"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));
        verify(claimFacade, never()).createClaim(any());
    }

    @Test
    void facadeSeesPartnerThroughHolder() throws Exception {
        given(partnerClientCacheService.find("client-pb"))
                .willReturn(Optional.of(partner("client-pb", "PB", true, Set.of("claim:create"))));
        AtomicReference<PartnerContext> partnerSeenByFacade = new AtomicReference<>();
        given(claimFacade.createClaim(any())).willAnswer(call -> {
            partnerSeenByFacade.set(PartnerContextHolder.current());
            return ClaimResBO.builder().status("RECEIVED").build();
        });

        mockMvc.perform(createClaim().header("X-Client-Id", "client-pb"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("RECEIVED"));
        assertThat(partnerSeenByFacade.get().clientId()).isEqualTo("client-pb");
        assertThat(partnerSeenByFacade.get().partnerCode()).isEqualTo(PartnerCode.PB);
    }

    private static MockHttpServletRequestBuilder createClaim() {
        return post("/api/v1/claims").contentType(MediaType.APPLICATION_JSON).content("{\"policyNo\":\"P001\"}");
    }

    private static PartnerClientResBO partner(String clientId, String partnerCode, boolean active,
                                              Set<String> permissions) {
        return PartnerClientResBO.builder()
                .clientId(clientId)
                .partnerCode(partnerCode)
                .active(active)
                .permissions(permissions)
                .build();
    }
}
