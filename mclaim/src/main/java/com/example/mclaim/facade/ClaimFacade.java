package com.example.mclaim.facade;

import com.example.mclaim.domain.ClaimReqBO;
import com.example.mclaim.domain.ClaimResBO;
import com.example.mclaim.service.claim.ClaimRuleRegistry;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class ClaimFacade {

    private final ClaimRuleRegistry claimRuleRegistry;

    /** The partner's rule for this API (partner.clients[client_id].rules, or STANDARD) decides which logic runs. */
    public ClaimResBO createClaim(ClaimReqBO request) {
        return claimRuleRegistry.forCurrentPartner().createClaim(request);
    }
}
