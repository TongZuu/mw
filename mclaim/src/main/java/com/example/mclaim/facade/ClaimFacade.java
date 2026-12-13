package com.example.mclaim.facade;

import com.example.mclaim.domain.ClaimReqBO;
import com.example.mclaim.domain.ClaimResBO;
import com.example.mclaim.flow.FlowApi;
import com.example.mclaim.security.PartnerContextHolder;
import com.example.mclaim.service.claim.ClaimFlowRegistry;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class ClaimFacade {

    private final ClaimFlowRegistry claimFlowRegistry;

    /** The partner's CLAIM flow from mdb's partner_flow decides which logic runs. */
    public ClaimResBO createClaim(ClaimReqBO request) {
        String flowName = PartnerContextHolder.current().flowFor(FlowApi.CLAIM);
        return claimFlowRegistry.get(flowName).createClaim(request);
    }
}
