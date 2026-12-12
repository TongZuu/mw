package com.example.mdb.controller;

import com.example.base.domain.ResponseSuccessBO;
import com.example.mdb.domain.PermissionBO;
import com.example.mdb.error.ErrorNotFoundException;
import com.example.mdb.error.ResultException;
import com.example.mdb.facade.PermissionFacade;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** Admin API for the permission master table. Internal only: not for partners. */
@RestController
@RequestMapping("/api/v1/permissions")
@RequiredArgsConstructor
public class PermissionController {

    private final PermissionFacade permissionFacade;

    @PostMapping("/list")
    public ResponseSuccessBO<List<PermissionBO>> listPermissions() {
        return ResponseSuccessBO.success(permissionFacade.listPermissions());
    }

    @PostMapping("/create")
    public ResponseSuccessBO<PermissionBO> createPermission(@RequestBody PermissionBO input) throws ResultException {
        return ResponseSuccessBO.success(permissionFacade.createPermission(input));
    }

    @PostMapping("/update")
    public ResponseSuccessBO<PermissionBO> updatePermission(@RequestBody PermissionBO input)
            throws ResultException, ErrorNotFoundException {
        return ResponseSuccessBO.success(permissionFacade.updatePermission(input));
    }

    @PostMapping("/delete")
    public ResponseSuccessBO<Void> deletePermission(@RequestBody PermissionBO input)
            throws ResultException, ErrorNotFoundException {
        permissionFacade.deletePermission(input);
        return ResponseSuccessBO.success(null);
    }
}
