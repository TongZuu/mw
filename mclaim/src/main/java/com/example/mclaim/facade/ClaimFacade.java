package com.example.mclaim.facade;

import com.example.mclaim.domain.ClaimReqBO;
import com.example.mclaim.domain.ClaimResBO;
import com.example.mclaim.rule.RuleApi;
import com.example.mclaim.security.PartnerContextHolder;
import com.example.mclaim.service.claim.ClaimRuleRegistry;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class ClaimFacade {

    private final ClaimRuleRegistry claimRuleRegistry;

    /** The partner's CLAIM rule from partner.clients[client_id].rules decides which logic runs. */
    public ClaimResBO createClaim(ClaimReqBO request) {
        String ruleName = PartnerContextHolder.current().ruleFor(RuleApi.CLAIM);
        return claimRuleRegistry.get(ruleName).createClaim(request);
    }
}
