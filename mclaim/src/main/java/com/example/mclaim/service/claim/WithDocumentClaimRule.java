package com.example.mclaim.service.claim;

import com.example.mclaim.domain.ClaimReqBO;
import com.example.mclaim.domain.ClaimResBO;
import org.springframework.stereotype.Service;

/**
 * EXAMPLE of a second rule, named after its behaviour: a claim that also needs documents.
 * Rename or replace it with the real difference. A partner uses it through
 * partner.clients[client_id].rules (CLAIM: WITH_DOCUMENT).
 */
@Service
public class WithDocumentClaimRule implements ClaimRule {

    public static final String NAME = "WITH_DOCUMENT";

    @Override
    public String ruleName() {
        return NAME;
    }

    @Override
    public ClaimResBO createClaim(ClaimReqBO request) {
        // The claim logic for this rule goes here, e.g. check and store the documents, then the standard steps.
        return ClaimResBO.builder().status("RECEIVED").build();
    }
}
