package com.example.mclaim.properties;

import org.junit.jupiter.api.Test;
import org.springframework.boot.context.properties.bind.Binder;
import org.springframework.boot.context.properties.source.ConfigurationPropertySources;
import org.springframework.boot.env.YamlPropertySourceLoader;
import org.springframework.core.env.PropertySource;
import org.springframework.core.io.ByteArrayResource;

import java.nio.charset.StandardCharsets;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/** partner.flows keys must reach the code exactly as written: mixed-case client_ids and API names with "_". */
class PartnerPropertiesFlowsBindingTest {

    @Test
    void bracketedKeysKeepCaseAndUnderscores() throws Exception {
        PartnerProperties properties = bind("""
                partner:
                  flows:
                    "[aBcD1234_Xy]":
                      "[CHECK_ELIGIBLE]": PRIOR_CLAIM_REQUIRED
                      "[CLAIM]": WITH_DOCUMENT
                """);

        assertThat(properties.getFlows()).containsOnlyKeys("aBcD1234_Xy");
        assertThat(properties.getFlows().get("aBcD1234_Xy"))
                .containsEntry("CHECK_ELIGIBLE", "PRIOR_CLAIM_REQUIRED")
                .containsEntry("CLAIM", "WITH_DOCUMENT");
    }

    @Test
    void missingSettingMeansNoExceptions() throws Exception {
        assertThat(bind("partner:\n  client-id-source: HEADER\n").getFlows()).isEmpty();
    }

    private static PartnerProperties bind(String yaml) throws Exception {
        List<PropertySource<?>> sources = new YamlPropertySourceLoader()
                .load("test", new ByteArrayResource(yaml.getBytes(StandardCharsets.UTF_8)));
        return new Binder(ConfigurationPropertySources.from(sources))
                .bindOrCreate("partner", PartnerProperties.class);
    }
}
