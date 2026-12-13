package com.example.mclaim.security;

import com.example.mclaim.constant.ClientIdSource;
import com.example.mclaim.intf.domain.PartnerClientResBO;
import com.example.mclaim.properties.PartnerProperties;
import com.example.mclaim.service.PartnerClientCacheService;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.PlainJWT;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.Map;
import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

class PartnerAuthFilterTest {

    private final PartnerClientCacheService cacheService = mock(PartnerClientCacheService.class);

    @AfterEach
    void clearContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void setsPartnerAndPermissionsFromHeader() throws Exception {
        given(cacheService.find("client-pa")).willReturn(Optional.of(partner("client-pa", "PA", true)));

        run(ClientIdSource.HEADER, requestWithHeader("client-pa"));

        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        assertThat(auth).isInstanceOf(PartnerAuthenticationToken.class);
        assertThat(auth.getName()).isEqualTo("client-pa");
        assertThat(auth.getAuthorities()).extracting(GrantedAuthority::getAuthority)
                .containsExactlyInAnyOrder("claim:create", "policy:read");
        PartnerContext partner = ((PartnerAuthenticationToken) auth).getPartner();
        assertThat(partner.partnerCode()).isEqualTo("PA");
        assertThat(partner.ruleFor("CLAIM")).isEqualTo("WITH_DOCUMENT");
    }

    @Test
    void leavesUnauthenticatedWhenHeaderMissing() throws Exception {
        run(ClientIdSource.HEADER, new MockHttpServletRequest());

        assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();
        verify(cacheService, never()).find(anyString());
    }

    @Test
    void usesDefaultClientIdWhenRequestHasNone() throws Exception {
        given(cacheService.find("client-pa")).willReturn(Optional.of(partner("client-pa", "PA", true)));

        run(ClientIdSource.HEADER, new MockHttpServletRequest(), "client-pa");

        PartnerContext partner = ((PartnerAuthenticationToken) SecurityContextHolder.getContext().getAuthentication())
                .getPartner();
        assertThat(partner.clientId()).isEqualTo("client-pa");
        assertThat(partner.permissions()).containsExactlyInAnyOrder("claim:create", "policy:read");
        assertThat(partner.ruleFor("CLAIM")).isEqualTo("WITH_DOCUMENT");
    }

    @Test
    void usesDefaultClientIdForJwtWithoutAzp() throws Exception {
        given(cacheService.find("client-pa")).willReturn(Optional.of(partner("client-pa", "PA", true)));
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader("Authorization", "Bearer " + new PlainJWT(new JWTClaimsSet.Builder().build()).serialize());

        run(ClientIdSource.BEARER_JWT, request, "client-pa");

        assertThat(SecurityContextHolder.getContext().getAuthentication().getName()).isEqualTo("client-pa");
    }

    @Test
    void unknownClientIdIsNotReplacedByDefault() throws Exception {
        given(cacheService.find("unknown")).willReturn(Optional.empty());

        run(ClientIdSource.HEADER, requestWithHeader("unknown"), "client-pa");

        assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();
        verify(cacheService, never()).find("client-pa");
    }

    @Test
    void sentClientIdWinsOverDefault() throws Exception {
        given(cacheService.find("client-pb")).willReturn(Optional.of(partner("client-pb", "PB", true)));

        run(ClientIdSource.HEADER, requestWithHeader("client-pb"), "client-pa");

        assertThat(SecurityContextHolder.getContext().getAuthentication().getName()).isEqualTo("client-pb");
    }

    @Test
    void inactiveDefaultPartnerGets401() throws Exception {
        given(cacheService.find("client-pa")).willReturn(Optional.of(partner("client-pa", "PA", false)));

        run(ClientIdSource.HEADER, new MockHttpServletRequest(), "client-pa");

        assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();
    }

    @Test
    void leavesUnauthenticatedForUnknownClient() throws Exception {
        given(cacheService.find("unknown")).willReturn(Optional.empty());

        run(ClientIdSource.HEADER, requestWithHeader("unknown"));

        assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();
    }

    @Test
    void leavesUnauthenticatedForInactiveClient() throws Exception {
        given(cacheService.find("client-pa")).willReturn(Optional.of(partner("client-pa", "PA", false)));

        run(ClientIdSource.HEADER, requestWithHeader("client-pa"));

        assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();
    }

    @Test
    void acceptsNewPartnerCodeWithoutCodeChange() throws Exception {
        given(cacheService.find("client-pz")).willReturn(Optional.of(partner("client-pz", "PZ", true)));

        run(ClientIdSource.HEADER, requestWithHeader("client-pz"));

        assertThat(SecurityContextHolder.getContext().getAuthentication().getName()).isEqualTo("client-pz");
        PartnerContext partner = ((PartnerAuthenticationToken) SecurityContextHolder.getContext().getAuthentication())
                .getPartner();
        assertThat(partner.ruleFor("CLAIM")).as("not in partner.clients").isEqualTo("STANDARD");
        assertThat(partner.permissions()).as("not in partner.clients").isEmpty();
    }

    @Test
    void readsAzpFromBearerJwt() throws Exception {
        given(cacheService.find("client-pb")).willReturn(Optional.of(partner("client-pb", "PB", true)));
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader("Authorization", "Bearer " + jwtWithAzp("client-pb"));

        run(ClientIdSource.BEARER_JWT, request);

        assertThat(SecurityContextHolder.getContext().getAuthentication().getName()).isEqualTo("client-pb");
    }

    @Test
    void ignoresClientIdHeaderInBearerJwtMode() throws Exception {
        given(cacheService.find("client-pb")).willReturn(Optional.of(partner("client-pb", "PB", true)));
        MockHttpServletRequest request = requestWithHeader("client-pa");
        request.addHeader("Authorization", "Bearer " + jwtWithAzp("client-pb"));

        run(ClientIdSource.BEARER_JWT, request);

        assertThat(SecurityContextHolder.getContext().getAuthentication().getName()).isEqualTo("client-pb");
        verify(cacheService, never()).find("client-pa");
    }

    @Test
    void leavesUnauthenticatedForUnreadableJwt() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader("Authorization", "Bearer not-a-jwt");

        run(ClientIdSource.BEARER_JWT, request);

        assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();
    }

    private void run(ClientIdSource source, MockHttpServletRequest request) throws Exception {
        run(source, request, null);
    }

    private void run(ClientIdSource source, MockHttpServletRequest request, String defaultClientId) throws Exception {
        MockFilterChain chain = new MockFilterChain();
        PartnerProperties.Client clientPa = new PartnerProperties.Client();
        clientPa.setPermissions(Set.of("claim:create", "policy:read"));
        clientPa.setRules(Map.of("CLAIM", "WITH_DOCUMENT"));
        new PartnerAuthFilter(cacheService, source, Map.of("client-pa", clientPa), defaultClientId)
                .doFilter(request, new MockHttpServletResponse(), chain);
        assertThat(chain.getRequest()).as("the filter always continues the chain").isNotNull();
    }

    private static MockHttpServletRequest requestWithHeader(String clientId) {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader(PartnerAuthFilter.CLIENT_ID_HEADER, clientId);
        return request;
    }

    private static PartnerClientResBO partner(String clientId, String partnerCode, boolean active) {
        return PartnerClientResBO.builder()
                .clientId(clientId)
                .partnerCode(partnerCode)
                .active(active)
                .build();
    }

    private static String jwtWithAzp(String azp) {
        return new PlainJWT(new JWTClaimsSet.Builder().claim("azp", azp).build()).serialize();
    }
}
