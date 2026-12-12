package com.example.mdb.service;

import com.example.mdb.domain.PermissionBO;
import com.example.mdb.error.ErrorNotFoundException;
import com.example.mdb.error.ResultException;
import com.example.mdb.repositories.PermissionRepository;
import com.example.mdb.repositories.models.PermissionDO;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

class PermissionServiceTest {

    private final PermissionRepository permissionRepository = mock(PermissionRepository.class);
    private final PermissionService service = new PermissionService(permissionRepository);

    @Test
    void createRefusesExistingCode() {
        given(permissionRepository.existsById("claim:create")).willReturn(true);

        assertThatThrownBy(() -> service.createPermission(new PermissionBO("claim:create", "Create a claim")))
                .isInstanceOf(ResultException.class)
                .hasMessageContaining("already exists");
    }

    @Test
    void deleteRefusesPermissionStillGivenToPartners() {
        given(permissionRepository.findById("claim:create"))
                .willReturn(Optional.of(PermissionDO.builder().code("claim:create").build()));
        given(permissionRepository.countPartnersWithPermission("claim:create")).willReturn(2L);

        assertThatThrownBy(() -> service.deletePermission(new PermissionBO("claim:create", null)))
                .isInstanceOf(ResultException.class)
                .hasMessageContaining("2 partner");
        verify(permissionRepository, never()).delete(any());
    }

    @Test
    void deleteRemovesUnusedPermission() throws Exception {
        PermissionDO unused = PermissionDO.builder().code("policy:read").build();
        given(permissionRepository.findById("policy:read")).willReturn(Optional.of(unused));
        given(permissionRepository.countPartnersWithPermission("policy:read")).willReturn(0L);

        service.deletePermission(new PermissionBO("policy:read", null));

        verify(permissionRepository).delete(unused);
    }

    @Test
    void updateThrowsNotFoundForUnknownCode() {
        given(permissionRepository.findById("unknown")).willReturn(Optional.empty());

        assertThatThrownBy(() -> service.updatePermission(new PermissionBO("unknown", "x")))
                .isInstanceOf(ErrorNotFoundException.class);
    }
}
