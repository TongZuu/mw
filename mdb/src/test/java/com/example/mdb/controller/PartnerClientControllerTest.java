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

import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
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
    void listReturnsAllPartners() throws Exception {
        given(partnerClientFacade.listPartnerClients()).willReturn(List.of(partner()));

        mockMvc.perform(get("/api/v1/partner-clients"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.result[0].clientId").value("client-pa"));
    }

    @Test
    void getReturnsPartnerWrappedInResponseSuccessBO() throws Exception {
        given(partnerClientFacade.getPartnerClient(argThat((PartnerClientBO input) -> "client-pa".equals(input.getClientId()))))
                .willReturn(partner());

        mockMvc.perform(get("/api/v1/partner-clients/client-pa"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("0"))
                .andExpect(jsonPath("$.result.clientId").value("client-pa"))
                .andExpect(jsonPath("$.result.partnerCode").value("PA"))
                .andExpect(jsonPath("$.result.apiKeyEnc").value("encrypted"))
                .andExpect(jsonPath("$.result.active").value(true))
                .andExpect(jsonPath("$.result.permissions[0]").value("claim:create"))
                .andExpect(jsonPath("$.result.callbackUrls.CLAIM_STATUS").value("https://pa.example.com/claim-status"));
    }

    @Test
    void getReturns404ForUnknownClient() throws Exception {
        given(partnerClientFacade.getPartnerClient(any())).willThrow(new ErrorNotFoundException("data not found"));

        mockMvc.perform(get("/api/v1/partner-clients/unknown"))
                .andExpect(status().isNotFound());
    }

    @Test
    void postCreatesAndNeverReturnsPlainApiKey() throws Exception {
        given(partnerClientFacade.createPartnerClient(any())).willReturn(partner());

        mockMvc.perform(post("/api/v1/partner-clients").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"clientId\":\"client-pa\",\"partnerCode\":\"PA\",\"apiKey\":\"plain-key\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.result.clientId").value("client-pa"))
                .andExpect(jsonPath("$.result.apiKey").doesNotExist());
        verify(partnerClientFacade).createPartnerClient(argThat(input -> "plain-key".equals(input.getApiKey())));
    }

    @Test
    void postReturns400ForInvalidInput() throws Exception {
        given(partnerClientFacade.createPartnerClient(any()))
                .willThrow(new ResultException("1", "Unknown permission(s): [claim:delte]"));

        mockMvc.perform(post("/api/v1/partner-clients").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"clientId\":\"client-pa\",\"partnerCode\":\"PA\",\"permissions\":[\"claim:delte\"]}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Unknown permission(s): [claim:delte]"));
    }

    @Test
    void patchUsesClientIdFromUrl() throws Exception {
        given(partnerClientFacade.updatePartnerClient(any())).willReturn(partner());

        mockMvc.perform(patch("/api/v1/partner-clients/client-pa").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"clientId\":\"other-client\",\"active\":false}"))
                .andExpect(status().isOk());
        verify(partnerClientFacade).updatePartnerClient(argThat(input ->
                "client-pa".equals(input.getClientId()) && Boolean.FALSE.equals(input.getActive())));
    }

    @Test
    void deleteUsesClientIdFromUrl() throws Exception {
        mockMvc.perform(delete("/api/v1/partner-clients/client-pa"))
                .andExpect(status().isOk());
        verify(partnerClientFacade).deletePartnerClient(argThat(input -> "client-pa".equals(input.getClientId())));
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
