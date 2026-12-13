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

/** partner.clients as written in the ConfigMap: keys must keep their case and "_", permissions keep their ":". */
class PartnerPropertiesClientsBindingTest {

    @Test
    void bindsPermissionsAndRulesWithBracketedKeys() throws Exception {
        PartnerProperties properties = bind("""
                partner:
                  clients:
                    "[aBcD1234_Xy]":
                      permissions: [claim:create, eligibility:check]
                      rules:
                        "[CHECK_ELIGIBLE]": PRIOR_CLAIM_REQUIRED
                        "[CLAIM]": WITH_DOCUMENT
                    "[eFgH5678]":
                      permissions: [claim:create]
                """);

        assertThat(properties.getClients()).containsOnlyKeys("aBcD1234_Xy", "eFgH5678");
        PartnerProperties.Client first = properties.getClients().get("aBcD1234_Xy");
        assertThat(first.getPermissions()).containsExactlyInAnyOrder("claim:create", "eligibility:check");
        assertThat(first.getRules())
                .containsEntry("CHECK_ELIGIBLE", "PRIOR_CLAIM_REQUIRED")
                .containsEntry("CLAIM", "WITH_DOCUMENT");
        assertThat(properties.getClients().get("eFgH5678").getRules()).isEmpty();
    }

    @Test
    void missingSettingMeansNoPartnersConfigured() throws Exception {
        assertThat(bind("partner:\n  client-id-source: HEADER\n").getClients()).isEmpty();
    }

    private static PartnerProperties bind(String yaml) throws Exception {
        List<PropertySource<?>> sources = new YamlPropertySourceLoader()
                .load("test", new ByteArrayResource(yaml.getBytes(StandardCharsets.UTF_8)));
        return new Binder(ConfigurationPropertySources.from(sources))
                .bindOrCreate("partner", PartnerProperties.class);
    }
}
