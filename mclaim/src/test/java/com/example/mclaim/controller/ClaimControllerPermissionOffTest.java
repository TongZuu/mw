package com.example.mclaim.controller;

import com.example.configuration.SecurityConfig;
import com.example.mclaim.domain.ClaimResBO;
import com.example.mclaim.facade.ClaimFacade;
import com.example.mclaim.intf.domain.PartnerClientResBO;
import com.example.mclaim.properties.PartnerProperties;
import com.example.mclaim.security.PartnerAuthEntryPoint;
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

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** partner.permission-check-enabled=false: no permission needed, but the partner must still be known and active. */
@WebMvcTest(controllers = ClaimController.class, properties = "partner.permission-check-enabled=false")
@Import({SecurityConfig.class, PartnerProperties.class, PartnerAuthEntryPoint.class, PartnerPermissionChecker.class})
class ClaimControllerPermissionOffTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private PartnerClientCacheService partnerClientCacheService;

    @MockBean
    private ClaimFacade claimFacade;

    @Test
    void partnerWithoutAnyPermissionCanCall() throws Exception {
        given(partnerClientCacheService.find("client-pa"))
                .willReturn(Optional.of(partner("client-pa", true)));
        given(claimFacade.createClaim(any())).willReturn(ClaimResBO.builder().status("RECEIVED").build());

        mockMvc.perform(createClaim().header("X-Client-Id", "client-pa"))
                .andExpect(status().isOk());
    }

    @Test
    void unknownPartnerStillGets401() throws Exception {
        given(partnerClientCacheService.find("unknown")).willReturn(Optional.empty());

        mockMvc.perform(createClaim().header("X-Client-Id", "unknown"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void inactivePartnerStillGets401() throws Exception {
        given(partnerClientCacheService.find("client-pa"))
                .willReturn(Optional.of(partner("client-pa", false)));

        mockMvc.perform(createClaim().header("X-Client-Id", "client-pa"))
                .andExpect(status().isUnauthorized());
    }

    private static MockHttpServletRequestBuilder createClaim() {
        return post("/api/v1/claims").contentType(MediaType.APPLICATION_JSON).content("{\"policyNo\":\"P001\"}");
    }

    private static PartnerClientResBO partner(String clientId, boolean active) {
        return PartnerClientResBO.builder()
                .clientId(clientId)
                .partnerCode("PA")
                .active(active)
                .permissions(Set.of())
                .build();
    }
}
