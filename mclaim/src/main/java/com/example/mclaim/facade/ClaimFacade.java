package com.example.mclaim.facade;

import com.example.mclaim.domain.ClaimReqBO;
import com.example.mclaim.domain.ClaimResBO;
import com.example.mclaim.security.PartnerContext;
import com.example.mclaim.service.claim.PartnerClaimServiceRegistry;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class ClaimFacade {

    private final PartnerClaimServiceRegistry partnerClaimServiceRegistry;

    public ClaimResBO createClaim(ClaimReqBO request, PartnerContext partner) {
        return partnerClaimServiceRegistry.get(partner.partnerCode()).createClaim(request, partner);
    }
}
