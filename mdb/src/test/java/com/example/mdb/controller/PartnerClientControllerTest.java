package com.example.mdb.controller;

import com.example.mdb.domain.PartnerClientBO;
import com.example.mdb.error.ErrorNotFoundException;
import com.example.mdb.error.ResultException;
import com.example.mdb.facade.PartnerClientFacade;
import com.example.mdb.repositories.models.PartnerClientDO;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.util.Map;
import java.util.Optional;
import java.util.Set;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(PartnerClientController.class)
class PartnerClientControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private PartnerClientFacade partnerClientFacade;

    @Test
    void lookupReturnsPartnerBuiltFromDO() throws Exception {
        given(partnerClientFacade.getPartnerClient("client-pa")).willReturn(Optional.of(partner()));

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
    void lookupReturns404ForUnknownClient() throws Exception {
        given(partnerClientFacade.getPartnerClient("unknown")).willReturn(Optional.empty());

        mockMvc.perform(get("/api/v1/partner-clients/unknown"))
                .andExpect(status().isNotFound());
    }

    @Test
    void createReadsPlainApiKeyAndNeverReturnsIt() throws Exception {
        given(partnerClientFacade.createPartnerClient(any())).willReturn(partner());

        mockMvc.perform(post("/api/v1/partner-clients/create").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"clientId\":\"client-pa\",\"partnerCode\":\"PA\",\"apiKey\":\"plain-key\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("0"))
                .andExpect(jsonPath("$.result.clientId").value("client-pa"))
                .andExpect(jsonPath("$.result.apiKey").doesNotExist());
        verify(partnerClientFacade).createPartnerClient(argThat(input -> "plain-key".equals(input.getApiKey())));
    }

    @Test
    void getReturns404ForUnknownClient() throws Exception {
        given(partnerClientFacade.getPartnerClient(any(PartnerClientBO.class)))
                .willThrow(new ErrorNotFoundException("data not found"));

        mockMvc.perform(post("/api/v1/partner-clients/get").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"clientId\":\"unknown\"}"))
                .andExpect(status().isNotFound());
    }

    @Test
    void createReturns400ForInvalidInput() throws Exception {
        given(partnerClientFacade.createPartnerClient(any()))
                .willThrow(new ResultException("1", "Unknown permission(s): [claim:delte]"));

        mockMvc.perform(post("/api/v1/partner-clients/create").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"clientId\":\"client-pa\",\"partnerCode\":\"PA\",\"permissions\":[\"claim:delte\"]}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Unknown permission(s): [claim:delte]"));
    }

    private static PartnerClientBO partner() {
        PartnerClientBO partner = new PartnerClientBO();
        partner.populateFromDO(PartnerClientDO.builder()
                .clientId("client-pa")
                .partnerCode("PA")
                .apiKeyEnc("encrypted")
                .active(true)
                .permissions(Set.of("claim:create"))
                .callbackUrls(Map.of("CLAIM_STATUS", "https://pa.example.com/claim-status"))
                .build());
        return partner;
    }
}
