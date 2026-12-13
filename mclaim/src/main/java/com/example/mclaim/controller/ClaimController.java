package com.example.mclaim.controller;

import com.example.mclaim.constant.Permission;
import com.example.mclaim.domain.ClaimReqBO;
import com.example.mclaim.domain.ClaimResBO;
import com.example.mclaim.facade.ClaimFacade;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Example of an existing controller after the change: one controller for all partners.
 * The only addition per endpoint is @PreAuthorize with its permission code, through @partnerPermission
 * so that partner.permission-check-enabled can switch all checks off.
 * No partner parameter: code below gets it from PartnerContextHolder.
 */
@RestController
@RequestMapping("/api/v1/claims")
@RequiredArgsConstructor
public class ClaimController {

    private final ClaimFacade claimFacade;

    @PostMapping
    @PreAuthorize("@partnerPermission.has('" + Permission.CREATE_CLAIM + "')")
    public ClaimResBO createClaim(@RequestBody ClaimReqBO request) {
        return claimFacade.createClaim(request);
    }
}
