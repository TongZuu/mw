package com.example.mclaim.service.claim;

import com.example.mclaim.domain.ClaimReqBO;
import com.example.mclaim.domain.ClaimResBO;
import com.example.mclaim.error.FlowNotFoundException;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ClaimFlowRegistryTest {

    private final StandardClaimFlow standard = new StandardClaimFlow();
    private final WithDocumentClaimFlow withDocument = new WithDocumentClaimFlow();

    @Test
    void findsFlowByName() {
        ClaimFlowRegistry registry = new ClaimFlowRegistry(List.of(standard, withDocument));

        assertThat(registry.get("STANDARD")).isSameAs(standard);
        assertThat(registry.get("WITH_DOCUMENT")).isSameAs(withDocument);
    }

    @Test
    void unknownFlowFailsInsteadOfFallingBack() {
        ClaimFlowRegistry registry = new ClaimFlowRegistry(List.of(standard, withDocument));

        assertThatThrownBy(() -> registry.get("WITH_DOCUMNET"))
                .isInstanceOf(FlowNotFoundException.class)
                .hasMessageContaining("CLAIM")
                .hasMessageContaining("WITH_DOCUMNET");
    }

    @Test
    void refusesToStartWithoutStandardFlow() {
        assertThatThrownBy(() -> new ClaimFlowRegistry(List.of(withDocument)))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("No STANDARD flow");
    }

    @Test
    void refusesToStartWithTwoFlowsOfSameName() {
        ClaimFlow anotherStandard = new ClaimFlow() {
            @Override
            public String flowName() {
                return "STANDARD";
            }

            @Override
            public ClaimResBO createClaim(ClaimReqBO request) {
                return null;
            }
        };

        assertThatThrownBy(() -> new ClaimFlowRegistry(List.of(standard, anotherStandard)))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Two CLAIM flows named STANDARD");
    }
}
