package com.example.mclaim.service.claim;

import com.example.mclaim.domain.ClaimReqBO;
import com.example.mclaim.domain.ClaimResBO;
import com.example.mclaim.flow.Flow;
import org.springframework.stereotype.Service;

/** The claim flow of every partner that has no CLAIM entry in partner.flows. */
@Service
public class StandardClaimFlow implements ClaimFlow {

    @Override
    public String flowName() {
        return Flow.STANDARD;
    }

    @Override
    public ClaimResBO createClaim(ClaimReqBO request) {
        // The existing claim logic goes here.
        // Need the clientId, e.g. to store it with the claim for later callbacks?
        // String clientId = PartnerContextHolder.currentClientId();
        return ClaimResBO.builder().status("RECEIVED").build();
    }
}
