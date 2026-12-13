package com.example.mdb.facade;

import com.example.mdb.domain.PermissionBO;
import com.example.mdb.error.ErrorNotFoundException;
import com.example.mdb.error.ResultException;
import com.example.mdb.service.PermissionService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
@RequiredArgsConstructor
public class PermissionFacade {

    private final PermissionService permissionService;

    public List<PermissionBO> listPermissions() {
        return permissionService.listPermissions();
    }

    public PermissionBO getPermission(PermissionBO input) throws ResultException, ErrorNotFoundException {
        return permissionService.getPermission(input);
    }

    public PermissionBO createPermission(PermissionBO input) throws ResultException {
        return permissionService.createPermission(input);
    }

    public PermissionBO updatePermission(PermissionBO input) throws ResultException, ErrorNotFoundException {
        return permissionService.updatePermission(input);
    }

    public void deletePermission(PermissionBO input) throws ResultException, ErrorNotFoundException {
        permissionService.deletePermission(input);
    }
}
