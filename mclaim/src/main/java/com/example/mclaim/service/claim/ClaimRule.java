package com.example.mclaim.service.claim;

import com.example.mclaim.domain.ClaimReqBO;
import com.example.mclaim.domain.ClaimResBO;
import com.example.mclaim.rule.Rule;

/**
 * One way of creating a claim. Add an implementation when a partner needs behaviour no rule has yet;
 * ClaimRuleRegistry finds it by ruleName(). Use PartnerContextHolder when the clientId is needed.
 */
public interface ClaimRule extends Rule {

    ClaimResBO createClaim(ClaimReqBO request);
}
