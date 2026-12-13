package com.example.mdb.controller;

import com.example.base.domain.ResponseSuccessBO;
import com.example.mdb.domain.PermissionBO;
import com.example.mdb.error.ErrorNotFoundException;
import com.example.mdb.error.ResultException;
import com.example.mdb.facade.PermissionFacade;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Permission master table. Internal admin API, not for partners.
 *
 * <pre>
 * GET    /api/v1/permissions          list
 * GET    /api/v1/permissions/{code}   get one, e.g. /api/v1/permissions/claim:create
 * POST   /api/v1/permissions          create
 * PATCH  /api/v1/permissions/{code}   change the description
 * DELETE /api/v1/permissions/{code}   delete (refused while a partner has it)
 * </pre>
 */
@RestController
@RequestMapping("/api/v1/permissions")
@RequiredArgsConstructor
public class PermissionController {

    private final PermissionFacade permissionFacade;

    @GetMapping
    public ResponseSuccessBO<List<PermissionBO>> listPermissions() {
        return ResponseSuccessBO.success(permissionFacade.listPermissions());
    }

    @GetMapping("/{code}")
    public ResponseSuccessBO<PermissionBO> getPermission(@PathVariable("code") String code)
            throws ResultException, ErrorNotFoundException {
        return ResponseSuccessBO.success(permissionFacade.getPermission(withCode(new PermissionBO(), code)));
    }

    @PostMapping
    public ResponseSuccessBO<PermissionBO> createPermission(@RequestBody PermissionBO input) throws ResultException {
        return ResponseSuccessBO.success(permissionFacade.createPermission(input));
    }

    /** The code in the URL wins over any code in the body. */
    @PatchMapping("/{code}")
    public ResponseSuccessBO<PermissionBO> updatePermission(@PathVariable("code") String code,
                                                            @RequestBody PermissionBO input)
            throws ResultException, ErrorNotFoundException {
        return ResponseSuccessBO.success(permissionFacade.updatePermission(withCode(input, code)));
    }

    @DeleteMapping("/{code}")
    public ResponseSuccessBO<Void> deletePermission(@PathVariable("code") String code)
            throws ResultException, ErrorNotFoundException {
        permissionFacade.deletePermission(withCode(new PermissionBO(), code));
        return ResponseSuccessBO.success(null);
    }

    private static PermissionBO withCode(PermissionBO input, String code) {
        input.setCode(code);
        return input;
    }
}
