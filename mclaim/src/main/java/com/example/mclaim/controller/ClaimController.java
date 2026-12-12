package com.example.mclaim.controller;

import com.example.mclaim.constant.Permission;
import com.example.mclaim.domain.ClaimReqBO;
import com.example.mclaim.domain.ClaimResBO;
import com.example.mclaim.facade.ClaimFacade;
import com.example.mclaim.security.PartnerAuthenticationToken;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Example of an existing controller after the change: one controller for all partners.
 * For each endpoint: add @PreAuthorize with its permission code, add the
 * PartnerAuthenticationToken parameter, and pass the partner on.
 */
@RestController
@RequestMapping("/api/v1/claims")
@RequiredArgsConstructor
public class ClaimController {

    private final ClaimFacade claimFacade;

    @PostMapping
    @PreAuthorize("hasAuthority('" + Permission.CLAIM_CREATE + "')")
    public ClaimResBO createClaim(@RequestBody ClaimReqBO request, PartnerAuthenticationToken auth) {
        return claimFacade.createClaim(request, auth.getPartner());
    }
}
