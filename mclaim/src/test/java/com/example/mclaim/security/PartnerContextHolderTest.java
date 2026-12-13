package com.example.mclaim.security;

import com.example.mclaim.constant.PartnerCode;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.TestingAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.List;
import java.util.Set;
import java.util.concurrent.CompletableFuture;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class PartnerContextHolderTest {

    private final PartnerContext partner = new PartnerContext("client-pa", PartnerCode.PA, Set.of("claim:create"));

    @AfterEach
    void clearContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void returnsPartnerSetByFilter() {
        SecurityContextHolder.getContext().setAuthentication(new PartnerAuthenticationToken(partner, List.of()));

        assertThat(PartnerContextHolder.current()).isEqualTo(partner);
        assertThat(PartnerContextHolder.currentClientId()).isEqualTo("client-pa");
    }

    @Test
    void throwsOutsidePartnerRequest() {
        assertThatThrownBy(PartnerContextHolder::current)
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("not inside a partner request");
    }

    @Test
    void throwsForOtherAuthentication() {
        SecurityContextHolder.getContext().setAuthentication(new TestingAuthenticationToken("user", null));

        assertThatThrownBy(PartnerContextHolder::current).isInstanceOf(IllegalStateException.class);
    }

    @Test
    void isNotAvailableOnAnotherThread() {
        SecurityContextHolder.getContext().setAuthentication(new PartnerAuthenticationToken(partner, List.of()));

        CompletableFuture<Void> onOtherThread = CompletableFuture.runAsync(PartnerContextHolder::current);

        assertThatThrownBy(onOtherThread::join).hasCauseInstanceOf(IllegalStateException.class);
    }
}
