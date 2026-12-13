package com.example.mclaim.flow;

import com.example.mclaim.properties.PartnerProperties;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Stops startup when partner.flows names an API or a flow that has no class, so a typo in the ConfigMap
 * fails the rollout instead of a partner's requests.
 *
 * <p>It cannot check the client_ids: mclaim does not know every partner at startup. A wrong client_id
 * means that partner silently uses STANDARD, so check client_ids against mdb when reviewing the change.
 */
@Slf4j
@Component
public class FlowConfigValidator {

    public FlowConfigValidator(PartnerProperties partnerProperties, List<FlowRegistry<?>> registries) {
        List<String> problems = new ArrayList<>();
        partnerProperties.getFlows().forEach((clientId, flows) -> flows.forEach((api, flowName) -> {
            Optional<FlowRegistry<?>> registry = registries.stream().filter(r -> r.api().equals(api)).findFirst();
            if (registry.isEmpty()) {
                problems.add("partner.flows." + clientId + "." + api + ": no API named " + api);
            } else if (!registry.get().has(flowName)) {
                problems.add("partner.flows." + clientId + "." + api + ": no " + api + " flow named " + flowName);
            }
        }));
        if (!problems.isEmpty()) {
            throw new IllegalStateException("Invalid partner.flows:\n  " + String.join("\n  ", problems));
        }
        log.info("partner.flows: {} partner(s) with a non-STANDARD flow", partnerProperties.getFlows().size());
    }
}
