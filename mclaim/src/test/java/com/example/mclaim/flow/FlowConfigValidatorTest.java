package com.example.mclaim.flow;

import com.example.mclaim.properties.PartnerProperties;
import com.example.mclaim.service.claim.ClaimFlowRegistry;
import com.example.mclaim.service.claim.StandardClaimFlow;
import com.example.mclaim.service.claim.WithDocumentClaimFlow;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class FlowConfigValidatorTest {

    private final List<FlowRegistry<?>> registries =
            List.of(new ClaimFlowRegistry(List.of(new StandardClaimFlow(), new WithDocumentClaimFlow())));

    @Test
    void acceptsKnownApiAndFlow() {
        assertThatCode(() -> new FlowConfigValidator(properties(Map.of(
                "client-pb", Map.of("CLAIM", "WITH_DOCUMENT"),
                "client-pc", Map.of("CLAIM", "STANDARD"))), registries))
                .doesNotThrowAnyException();
    }

    @Test
    void acceptsEmptyConfig() {
        assertThatCode(() -> new FlowConfigValidator(properties(Map.of()), registries)).doesNotThrowAnyException();
    }

    @Test
    void refusesUnknownFlowName() {
        assertThatThrownBy(() -> new FlowConfigValidator(
                properties(Map.of("client-pb", Map.of("CLAIM", "WITH_DOCUMNET"))), registries))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("partner.flows.client-pb.CLAIM: no CLAIM flow named WITH_DOCUMNET");
    }

    @Test
    void refusesUnknownApi() {
        assertThatThrownBy(() -> new FlowConfigValidator(
                properties(Map.of("client-pb", Map.of("CLAM", "WITH_DOCUMENT"))), registries))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("partner.flows.client-pb.CLAM: no API named CLAM");
    }

    @Test
    void springPassesRegistriesAndStopsStartupOnTypo() {
        ApplicationContextRunner runner = new ApplicationContextRunner()
                .withUserConfiguration(StandardClaimFlow.class, WithDocumentClaimFlow.class,
                        ClaimFlowRegistry.class, FlowConfigValidator.class);

        runner.withBean(PartnerProperties.class, () -> properties(Map.of("pb", Map.of("CLAIM", "WITH_DOCUMENT"))))
                .run(context -> assertThat(context).hasNotFailed().hasSingleBean(FlowConfigValidator.class));
        runner.withBean(PartnerProperties.class, () -> properties(Map.of("pb", Map.of("CLAIM", "TYPO"))))
                .run(context -> assertThat(context).hasFailed()
                        .getFailure().rootCause().hasMessageContaining("no CLAIM flow named TYPO"));
    }

    private static PartnerProperties properties(Map<String, Map<String, String>> flows) {
        PartnerProperties properties = new PartnerProperties();
        properties.setFlows(flows);
        return properties;
    }
}
