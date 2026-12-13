package com.example.mclaim.rule;

import com.example.mclaim.error.RuleNotFoundException;
import com.example.mclaim.security.PartnerContextHolder;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Finds the rule of one API by name. Extend it once per API and let Spring pass in that API's rules:
 * see ClaimRuleRegistry.
 *
 * <p>Fails at startup when two rules share a name or there is no STANDARD rule, so these mistakes
 * never reach a request.
 */
public abstract class RuleRegistry<T extends Rule> {

    private final String api;
    private final Map<String, T> rules = new HashMap<>();

    protected RuleRegistry(String api, List<T> ruleBeans) {
        this.api = api;
        for (T rule : ruleBeans) {
            T previous = rules.put(rule.ruleName(), rule);
            if (previous != null) {
                throw new IllegalStateException("Two " + api + " rules named " + rule.ruleName() + ": "
                        + previous.getClass().getSimpleName() + " and " + rule.getClass().getSimpleName());
            }
        }
        if (!rules.containsKey(Rule.STANDARD)) {
            throw new IllegalStateException("No " + Rule.STANDARD + " rule for " + api);
        }
    }

    /** The API these rules belong to, as used in partner.clients[client_id].rules, e.g. CLAIM. */
    public String api() {
        return api;
    }

    public boolean has(String ruleName) {
        return rules.containsKey(ruleName);
    }

    /**
     * The rule the partner of the current request uses for this registry's API: the one in
     * partner.clients[client_id].rules, or STANDARD. Use this in facades, so the API name is written only once,
     * in the registry's constructor. Works only on the request's thread, like PartnerContextHolder.
     */
    public T forCurrentPartner() {
        return get(PartnerContextHolder.current().ruleFor(api));
    }

    /**
     * Throws RuleNotFoundException when no rule has this name. PartnerConfigValidator checks partner.clients[client_id].rules
     * at startup, so this happens only if that check is bypassed.
     * It never falls back to STANDARD: running the wrong logic for a partner is worse than failing.
     */
    public T get(String ruleName) {
        T rule = rules.get(ruleName);
        if (rule == null) {
            throw new RuleNotFoundException(api, ruleName);
        }
        return rule;
    }
}
