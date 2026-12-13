package com.example.mclaim.properties;

import com.example.mclaim.constant.Permission;
import com.example.mclaim.rule.RuleRegistry;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * Stops startup when partner.clients names a permission, API or rule that has no code, so a typo in the
 * ConfigMap fails the rollout instead of a partner's requests.
 *
 * <p>It cannot check the client_ids: mclaim does not know every partner at startup. A wrong client_id means
 * that partner gets no permissions and STANDARD rules, so compare client_ids with mdb when reviewing a change.
 */
@Slf4j
@Component
public class PartnerConfigValidator {

    public PartnerConfigValidator(PartnerProperties partnerProperties, List<RuleRegistry<?>> registries) {
        Set<String> knownPermissions = Permission.all();
        List<String> problems = new ArrayList<>();

        partnerProperties.getClients().forEach((clientId, client) -> {
            String prefix = "partner.clients." + clientId;
            client.getPermissions().stream()
                    .filter(permission -> !knownPermissions.contains(permission))
                    .forEach(permission -> problems.add(prefix + ".permissions: no permission " + permission));
            client.getRules().forEach((api, ruleName) -> {
                Optional<RuleRegistry<?>> registry = registries.stream().filter(r -> r.api().equals(api)).findFirst();
                if (registry.isEmpty()) {
                    problems.add(prefix + ".rules." + api + ": no API named " + api);
                } else if (!registry.get().has(ruleName)) {
                    problems.add(prefix + ".rules." + api + ": no " + api + " rule named " + ruleName);
                }
            });
        });

        if (!problems.isEmpty()) {
            throw new IllegalStateException("Invalid partner.clients:\n  " + String.join("\n  ", problems));
        }
        log.info("partner.clients: {} partner(s) configured", partnerProperties.getClients().size());
    }
}
