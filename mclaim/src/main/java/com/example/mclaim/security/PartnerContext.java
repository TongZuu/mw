package com.example.mclaim.security;

import com.example.mclaim.flow.Flow;

import java.util.Map;
import java.util.Set;

/**
 * The partner making the current request. Only active partners get one.
 *
 * @param partnerCode a label from mdb, for logs only: no code decides anything by it
 * @param flows       api → flow name, from partner.flows in application.yml
 */
public record PartnerContext(String clientId, String partnerCode, Set<String> permissions, Map<String, String> flows) {

    public PartnerContext {
        permissions = permissions == null ? Set.of() : Set.copyOf(permissions);
        flows = flows == null ? Map.of() : Map.copyOf(flows);
    }

    /** The flow this partner uses for an API: the one in partner.flows, or STANDARD when none is set. */
    public String flowFor(String api) {
        return flows.getOrDefault(api, Flow.STANDARD);
    }
}
