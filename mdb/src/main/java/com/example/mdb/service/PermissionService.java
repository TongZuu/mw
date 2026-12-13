package com.example.mdb.service;

import com.example.mdb.domain.PermissionBO;
import com.example.mdb.error.ErrorNotFoundException;
import com.example.mdb.error.ResultException;
import com.example.mdb.repositories.PermissionRepository;
import com.example.mdb.repositories.models.PermissionDO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.List;

/**
 * CRUD for the permission master table.
 * rollbackFor = Exception.class: the exceptions here are checked, and Spring does not roll back on those by default.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class PermissionService {

    private final PermissionRepository permissionRepository;

    @Transactional(readOnly = true)
    public List<PermissionBO> listPermissions() {
        return permissionRepository.findAll().stream().map(PermissionService::toBO).toList();
    }

    @Transactional(readOnly = true)
    public PermissionBO getPermission(PermissionBO input) throws ResultException, ErrorNotFoundException {
        requireCode(input);
        return toBO(findPermission(input.getCode()));
    }

    @Transactional(rollbackFor = Exception.class)
    public PermissionBO createPermission(PermissionBO input) throws ResultException {
        requireCode(input);
        if (permissionRepository.existsById(input.getCode())) {
            throw new ResultException("1", "Permission already exists: " + input.getCode());
        }
        PermissionDO saved = permissionRepository.save(PermissionDO.builder()
                .code(input.getCode())
                .description(input.getDescription())
                .build());
        log.info("PermissionService :: created permission {}", saved.getCode());
        return toBO(saved);
    }

    /** Only the description can change. To rename a code, create the new one and delete the old one. */
    @Transactional(rollbackFor = Exception.class)
    public PermissionBO updatePermission(PermissionBO input) throws ResultException, ErrorNotFoundException {
        requireCode(input);
        PermissionDO permission = findPermission(input.getCode());
        permission.setDescription(input.getDescription());
        return toBO(permission);
    }

    /** Refused while a partner still has the permission. */
    @Transactional(rollbackFor = Exception.class)
    public void deletePermission(PermissionBO input) throws ResultException, ErrorNotFoundException {
        requireCode(input);
        PermissionDO permission = findPermission(input.getCode());
        long partners = permissionRepository.countPartnersWithPermission(permission.getCode());
        if (partners > 0) {
            throw new ResultException("1", "Permission " + permission.getCode() + " is still given to "
                    + partners + " partner(s); remove it from them first");
        }
        permissionRepository.delete(permission);
        log.info("PermissionService :: deleted permission {}", permission.getCode());
    }

    private PermissionDO findPermission(String code) throws ErrorNotFoundException {
        return permissionRepository.findById(code)
                .orElseThrow(() -> new ErrorNotFoundException("data not found"));
    }

    private static void requireCode(PermissionBO input) throws ResultException {
        if (input == null || !StringUtils.hasText(input.getCode())) {
            throw new ResultException("1", "code is required");
        }
    }

    private static PermissionBO toBO(PermissionDO permissionDO) {
        PermissionBO response = new PermissionBO();
        response.populateFromDO(permissionDO);
        return response;
    }
}
