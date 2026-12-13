package com.example.mclaim.facade;

import com.example.mclaim.domain.ClaimReqBO;
import com.example.mclaim.domain.ClaimResBO;
import com.example.mclaim.security.PartnerAuthenticationToken;
import com.example.mclaim.security.PartnerContext;
import com.example.mclaim.service.claim.ClaimRuleRegistry;
import com.example.mclaim.service.claim.StandardClaimRule;
import com.example.mclaim.service.claim.WithDocumentClaimRule;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

class ClaimFacadeTest {

    private final StandardClaimRule standard = mock(StandardClaimRule.class);
    private final WithDocumentClaimRule withDocument = mock(WithDocumentClaimRule.class);
    private final ClaimReqBO request = new ClaimReqBO();
    private ClaimFacade facade;

    @AfterEach
    void clearContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void partnerWithoutRuleSettingUsesStandard() {
        givenRequestFrom(Map.of());
        given(standard.createClaim(any())).willReturn(ClaimResBO.builder().status("STANDARD").build());

        assertThat(facade.createClaim(request).getStatus()).isEqualTo("STANDARD");
        verify(withDocument, never()).createClaim(any());
    }

    @Test
    void partnerWithRuleSettingUsesThatRule() {
        givenRequestFrom(Map.of("CLAIM", "WITH_DOCUMENT"));
        given(withDocument.createClaim(any())).willReturn(ClaimResBO.builder().status("WITH_DOCUMENT").build());

        assertThat(facade.createClaim(request).getStatus()).isEqualTo("WITH_DOCUMENT");
        verify(standard, never()).createClaim(any());
    }

    @Test
    void ruleOfAnotherApiDoesNotChangeClaim() {
        givenRequestFrom(Map.of("POLICY", "WITH_DOCUMENT"));
        given(standard.createClaim(any())).willReturn(ClaimResBO.builder().status("STANDARD").build());

        assertThat(facade.createClaim(request).getStatus()).isEqualTo("STANDARD");
    }

    private void givenRequestFrom(Map<String, String> rules) {
        given(standard.ruleName()).willReturn("STANDARD");
        given(withDocument.ruleName()).willReturn("WITH_DOCUMENT");
        facade = new ClaimFacade(new ClaimRuleRegistry(List.of(standard, withDocument)));
        PartnerContext partner = new PartnerContext("client-new", "NEW", Set.of(), rules);
        SecurityContextHolder.getContext().setAuthentication(new PartnerAuthenticationToken(partner, List.of()));
    }
}
