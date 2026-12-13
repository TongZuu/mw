package com.example.mclaim.properties;

import com.example.mclaim.rule.RuleRegistry;
import com.example.mclaim.service.claim.ClaimRuleRegistry;
import com.example.mclaim.service.claim.StandardClaimRule;
import com.example.mclaim.service.claim.WithDocumentClaimRule;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;

import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class PartnerConfigValidatorTest {

    private final List<RuleRegistry<?>> registries =
            List.of(new ClaimRuleRegistry(List.of(new StandardClaimRule(), new WithDocumentClaimRule())));

    @Test
    void acceptsKnownPermissionsApisAndRules() {
        assertThatCode(() -> new PartnerConfigValidator(properties(Map.of(
                "client-pa", client(Set.of("claim:create", "policy:read"), Map.of()),
                "client-pb", client(Set.of("claim:create"), Map.of("CLAIM", "WITH_DOCUMENT")))), registries))
                .doesNotThrowAnyException();
    }

    @Test
    void acceptsEmptyConfig() {
        assertThatCode(() -> new PartnerConfigValidator(properties(Map.of()), registries)).doesNotThrowAnyException();
    }

    @Test
    void refusesUnknownPermission() {
        assertThatThrownBy(() -> new PartnerConfigValidator(
                properties(Map.of("client-pb", client(Set.of("claim:creat"), Map.of()))), registries))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("partner.clients.client-pb.permissions: no permission claim:creat");
    }

    @Test
    void refusesUnknownRuleName() {
        assertThatThrownBy(() -> new PartnerConfigValidator(
                properties(Map.of("client-pb", client(Set.of(), Map.of("CLAIM", "WITH_DOCUMNET")))), registries))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("partner.clients.client-pb.rules.CLAIM: no CLAIM rule named WITH_DOCUMNET");
    }

    @Test
    void refusesUnknownApi() {
        assertThatThrownBy(() -> new PartnerConfigValidator(
                properties(Map.of("client-pb", client(Set.of(), Map.of("CLAM", "WITH_DOCUMENT")))), registries))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("partner.clients.client-pb.rules.CLAM: no API named CLAM");
    }

    @Test
    void acceptsDefaultClientIdThatIsConfigured() {
        PartnerProperties properties = properties(Map.of("pa-legacy", client(Set.of("claim:create"), Map.of())));
        properties.setDefaultClientId("pa-legacy");

        assertThatCode(() -> new PartnerConfigValidator(properties, registries)).doesNotThrowAnyException();
    }

    @Test
    void refusesDefaultClientIdThatIsNotConfigured() {
        PartnerProperties properties = properties(Map.of("client-pb", client(Set.of("claim:create"), Map.of())));
        properties.setDefaultClientId("pa-legacy");

        assertThatThrownBy(() -> new PartnerConfigValidator(properties, registries))
                .hasMessageContaining("partner.default-client-id: pa-legacy is not in partner.clients");
    }

    @Test
    void listsEveryProblemAtOnce() {
        assertThatThrownBy(() -> new PartnerConfigValidator(properties(Map.of(
                "client-pb", client(Set.of("claim:creat"), Map.of("CLAIM", "TYPO")))), registries))
                .hasMessageContaining("no permission claim:creat")
                .hasMessageContaining("no CLAIM rule named TYPO");
    }

    @Test
    void springPassesRegistriesAndStopsStartupOnTypo() {
        ApplicationContextRunner runner = new ApplicationContextRunner()
                .withUserConfiguration(StandardClaimRule.class, WithDocumentClaimRule.class,
                        ClaimRuleRegistry.class, PartnerConfigValidator.class);

        runner.withBean(PartnerProperties.class, () -> properties(Map.of(
                        "pb", client(Set.of("claim:create"), Map.of("CLAIM", "WITH_DOCUMENT")))))
                .run(context -> assertThat(context).hasNotFailed().hasSingleBean(PartnerConfigValidator.class));
        runner.withBean(PartnerProperties.class, () -> properties(Map.of(
                        "pb", client(Set.of("claim:create"), Map.of("CLAIM", "TYPO")))))
                .run(context -> assertThat(context).hasFailed()
                        .getFailure().rootCause().hasMessageContaining("no CLAIM rule named TYPO"));
    }

    private static PartnerProperties properties(Map<String, PartnerProperties.Client> clients) {
        PartnerProperties properties = new PartnerProperties();
        properties.setClients(clients);
        return properties;
    }

    private static PartnerProperties.Client client(Set<String> permissions, Map<String, String> rules) {
        PartnerProperties.Client client = new PartnerProperties.Client();
        client.setPermissions(permissions);
        client.setRules(rules);
        return client;
    }
}
