package com.example.mclaim.service.claim;

import com.example.mclaim.domain.ClaimReqBO;
import com.example.mclaim.domain.ClaimResBO;
import com.example.mclaim.rule.Rule;
import org.springframework.stereotype.Service;

/** The claim rule of every partner that has no CLAIM entry in partner.clients[client_id].rules. */
@Service
public class StandardClaimRule implements ClaimRule {

    @Override
    public String ruleName() {
        return Rule.STANDARD;
    }

    @Override
    public ClaimResBO createClaim(ClaimReqBO request) {
        // The existing claim logic goes here.
        // Need the clientId, e.g. to store it with the claim for later callbacks?
        // String clientId = PartnerContextHolder.currentClientId();
        return ClaimResBO.builder().status("RECEIVED").build();
    }
}
