package com.example.mclaim.facade;

import com.example.mclaim.domain.ClaimReqBO;
import com.example.mclaim.domain.ClaimResBO;
import com.example.mclaim.security.PartnerContextHolder;
import com.example.mclaim.service.claim.PartnerClaimServiceRegistry;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class ClaimFacade {

    private final PartnerClaimServiceRegistry partnerClaimServiceRegistry;

    public ClaimResBO createClaim(ClaimReqBO request) {
        return partnerClaimServiceRegistry.get(PartnerContextHolder.current().partnerCode()).createClaim(request);
    }
}
