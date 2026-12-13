package com.example.mclaim.service.claim;

import com.example.mclaim.domain.ClaimReqBO;
import com.example.mclaim.domain.ClaimResBO;
import com.example.mclaim.error.RuleNotFoundException;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ClaimRuleRegistryTest {

    private final StandardClaimRule standard = new StandardClaimRule();
    private final WithDocumentClaimRule withDocument = new WithDocumentClaimRule();

    @Test
    void findsRuleByName() {
        ClaimRuleRegistry registry = new ClaimRuleRegistry(List.of(standard, withDocument));

        assertThat(registry.get("STANDARD")).isSameAs(standard);
        assertThat(registry.get("WITH_DOCUMENT")).isSameAs(withDocument);
    }

    @Test
    void unknownRuleFailsInsteadOfFallingBack() {
        ClaimRuleRegistry registry = new ClaimRuleRegistry(List.of(standard, withDocument));

        assertThatThrownBy(() -> registry.get("WITH_DOCUMNET"))
                .isInstanceOf(RuleNotFoundException.class)
                .hasMessageContaining("CLAIM")
                .hasMessageContaining("WITH_DOCUMNET");
    }

    @Test
    void refusesToStartWithoutStandardRule() {
        assertThatThrownBy(() -> new ClaimRuleRegistry(List.of(withDocument)))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("No STANDARD rule");
    }

    @Test
    void refusesToStartWithTwoRulesOfSameName() {
        ClaimRule anotherStandard = new ClaimRule() {
            @Override
            public String ruleName() {
                return "STANDARD";
            }

            @Override
            public ClaimResBO createClaim(ClaimReqBO request) {
                return null;
            }
        };

        assertThatThrownBy(() -> new ClaimRuleRegistry(List.of(standard, anotherStandard)))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Two CLAIM rules named STANDARD");
    }
}
