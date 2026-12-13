package com.example.mclaim.service.claim;

import com.example.mclaim.domain.ClaimReqBO;
import com.example.mclaim.domain.ClaimResBO;
import org.springframework.stereotype.Service;

/**
 * EXAMPLE of a second flow, named after its behaviour: a claim that also needs documents.
 * Rename or replace it with the real difference. A partner uses it through partner.flows
 * (CLAIM: WITH_DOCUMENT under its client_id).
 */
@Service
public class WithDocumentClaimFlow implements ClaimFlow {

    public static final String NAME = "WITH_DOCUMENT";

    @Override
    public String flowName() {
        return NAME;
    }

    @Override
    public ClaimResBO createClaim(ClaimReqBO request) {
        // The claim logic for this flow goes here, e.g. check and store the documents, then the standard steps.
        return ClaimResBO.builder().status("RECEIVED").build();
    }
}
