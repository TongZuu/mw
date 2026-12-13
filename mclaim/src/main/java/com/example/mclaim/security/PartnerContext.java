package com.example.mclaim.security;

import com.example.mclaim.rule.Rule;

import java.util.Map;
import java.util.Set;

/**
 * The partner making the current request. Only active partners get one.
 *
 * @param partnerCode a label from mdb, for logs only: no code decides anything by it
 * @param rules       api → rule name, from partner.clients[client_id].rules in application.yml
 */
public record PartnerContext(String clientId, String partnerCode, Set<String> permissions, Map<String, String> rules) {

    public PartnerContext {
        permissions = permissions == null ? Set.of() : Set.copyOf(permissions);
        rules = rules == null ? Map.of() : Map.copyOf(rules);
    }

    /** The rule this partner uses for an API: the one in partner.clients[client_id].rules, or STANDARD when none is set. */
    public String ruleFor(String api) {
        return rules.getOrDefault(api, Rule.STANDARD);
    }
}
