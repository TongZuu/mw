package com.example.mdb.controller;

import com.example.mdb.domain.PartnerClientBO;
import com.example.mdb.facade.PartnerClientFacade;
import com.example.mdb.repositories.models.PartnerClientDO;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.Map;
import java.util.Optional;
import java.util.Set;

import static org.mockito.BDDMockito.given;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(PartnerClientController.class)
class PartnerClientControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private PartnerClientFacade partnerClientFacade;

    @Test
    void returnsPartnerBuiltFromDO() throws Exception {
        PartnerClientBO partner = new PartnerClientBO();
        partner.populateFromDO(PartnerClientDO.builder()
                .clientId("client-pa")
                .partnerCode("PA")
                .apiKeyEnc("encrypted")
                .active(true)
                .permissions(Set.of("claim:create"))
                .callbackUrls(Map.of("CLAIM_STATUS", "https://pa.example.com/claim-status"))
                .build());
        given(partnerClientFacade.getPartnerClient("client-pa")).willReturn(Optional.of(partner));

        mockMvc.perform(get("/api/v1/partner-clients/client-pa"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.clientId").value("client-pa"))
                .andExpect(jsonPath("$.partnerCode").value("PA"))
                .andExpect(jsonPath("$.apiKeyEnc").value("encrypted"))
                .andExpect(jsonPath("$.active").value(true))
                .andExpect(jsonPath("$.permissions[0]").value("claim:create"))
                .andExpect(jsonPath("$.callbackUrls.CLAIM_STATUS").value("https://pa.example.com/claim-status"));
    }

    @Test
    void returns404ForUnknownClient() throws Exception {
        given(partnerClientFacade.getPartnerClient("unknown")).willReturn(Optional.empty());

        mockMvc.perform(get("/api/v1/partner-clients/unknown"))
                .andExpect(status().isNotFound());
    }
}
