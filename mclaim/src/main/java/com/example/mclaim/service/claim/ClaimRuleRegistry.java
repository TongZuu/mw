package com.example.mclaim.service.claim;

import com.example.mclaim.rule.RuleApi;
import com.example.mclaim.rule.RuleRegistry;
import org.springframework.stereotype.Component;

import java.util.List;

/** The claim rules by name. Spring passes in every ClaimRule bean. */
@Component
public class ClaimRuleRegistry extends RuleRegistry<ClaimRule> {

    public ClaimRuleRegistry(List<ClaimRule> claimRules) {
        super(RuleApi.CLAIM, claimRules);
    }
}
