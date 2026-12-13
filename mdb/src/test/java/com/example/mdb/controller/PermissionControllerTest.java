package com.example.mdb.controller;

import com.example.mdb.domain.PermissionBO;
import com.example.mdb.error.ResultException;
import com.example.mdb.facade.PermissionFacade;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.willThrow;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(PermissionController.class)
class PermissionControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private PermissionFacade permissionFacade;

    @Test
    void listReturnsAllPermissions() throws Exception {
        given(permissionFacade.listPermissions()).willReturn(List.of(new PermissionBO("claim:create", "Create a claim")));

        mockMvc.perform(get("/api/v1/permissions"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.result[0].code").value("claim:create"));
    }

    @Test
    void getReadsCodeWithColonFromUrl() throws Exception {
        given(permissionFacade.getPermission(any())).willReturn(new PermissionBO("claim:create", "Create a claim"));

        mockMvc.perform(get("/api/v1/permissions/claim:create"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.result.description").value("Create a claim"));
        verify(permissionFacade).getPermission(argThat(input -> "claim:create".equals(input.getCode())));
    }

    @Test
    void postCreates() throws Exception {
        given(permissionFacade.createPermission(any())).willReturn(new PermissionBO("claim:read", "Read a claim"));

        mockMvc.perform(post("/api/v1/permissions").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"code\":\"claim:read\",\"description\":\"Read a claim\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.result.code").value("claim:read"));
    }

    @Test
    void patchUsesCodeFromUrl() throws Exception {
        given(permissionFacade.updatePermission(any())).willReturn(new PermissionBO("claim:create", "New text"));

        mockMvc.perform(patch("/api/v1/permissions/claim:create").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"description\":\"New text\"}"))
                .andExpect(status().isOk());
        verify(permissionFacade).updatePermission(argThat(input ->
                "claim:create".equals(input.getCode()) && "New text".equals(input.getDescription())));
    }

    @Test
    void deleteReturns400WhilePermissionIsInUse() throws Exception {
        willThrow(new ResultException("1", "Permission claim:create is still given to 2 partner(s)"))
                .given(permissionFacade).deletePermission(any());

        mockMvc.perform(delete("/api/v1/permissions/claim:create"))
                .andExpect(status().isBadRequest());
    }
}
