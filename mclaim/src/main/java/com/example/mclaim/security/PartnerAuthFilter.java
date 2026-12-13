package com.example.mclaim.security;

import com.example.mclaim.constant.ClientIdSource;
import com.example.mclaim.intf.domain.PartnerClientResBO;
import com.example.mclaim.properties.PartnerProperties;
import com.example.mclaim.service.PartnerClientCacheService;
import com.nimbusds.jwt.JWTParser;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.MDC;
import org.springframework.http.HttpHeaders;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.text.ParseException;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/**
 * Identifies the partner from the request the sidecar forwards and sets a PartnerAuthenticationToken.
 * When the client_id is unknown or inactive, it sets nothing and Spring Security answers 401. When it is
 * missing, the request is the partner in partner.default-client-id if that is set, and 401 otherwise.
 *
 * <p>Not a @Component on purpose: SecurityConfig creates it, so Spring Boot does not also register it
 * as a plain servlet filter.
 */
@Slf4j
@RequiredArgsConstructor
public class PartnerAuthFilter extends OncePerRequestFilter {

    public static final String CLIENT_ID_HEADER = "X-Client-Id";
    private static final String BEARER_PREFIX = "Bearer ";
    private static final String AZP_CLAIM = "azp";
    private static final String MDC_CLIENT_ID = "clientId";
    private static final String MDC_PARTNER = "partner";
    /** A partner in mdb but not in partner.clients: no permissions, STANDARD rules. */
    private static final PartnerProperties.Client NOT_CONFIGURED = new PartnerProperties.Client();

    private final PartnerClientCacheService partnerClientCacheService;
    private final ClientIdSource clientIdSource;
    /** client_id → permissions and rules, from partner.clients in application.yml */
    private final Map<String, PartnerProperties.Client> clients;
    /** partner.default-client-id: the partner of requests that carry no client_id. Null or blank = none. */
    private final String defaultClientId;

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {
        try {
            resolveClientId(request)
                    .or(this::defaultClientId)
                    .flatMap(partnerClientCacheService::find)
                    .filter(PartnerClientResBO::isActive)
                    .map(this::toPartnerContext)
                    .ifPresent(PartnerAuthFilter::authenticate);
            filterChain.doFilter(request, response);
        } finally {
            MDC.remove(MDC_CLIENT_ID);
            MDC.remove(MDC_PARTNER);
        }
    }

    private Optional<String> resolveClientId(HttpServletRequest request) {
        String clientId = switch (clientIdSource) {
            case HEADER -> request.getHeader(CLIENT_ID_HEADER);
            case BEARER_JWT -> clientIdFromBearerToken(request.getHeader(HttpHeaders.AUTHORIZATION));
        };
        return Optional.ofNullable(clientId).map(String::trim).filter(value -> !value.isEmpty());
    }

    /** Only for requests with no client_id. A client_id that is sent but unknown still gets 401. */
    private Optional<String> defaultClientId() {
        if (defaultClientId == null || defaultClientId.isBlank()) {
            return Optional.empty();
        }
        log.debug("No client_id in the request: using partner.default-client-id {}", defaultClientId);
        return Optional.of(defaultClientId.trim());
    }

    /** Reads azp without checking the signature: the sidecar has already validated this token with Auth0. */
    private static String clientIdFromBearerToken(String authorization) {
        if (authorization == null || !authorization.startsWith(BEARER_PREFIX)) {
            return null;
        }
        try {
            return JWTParser.parse(authorization.substring(BEARER_PREFIX.length()).trim())
                    .getJWTClaimsSet()
                    .getStringClaim(AZP_CLAIM);
        } catch (ParseException e) {
            log.warn("Bearer token is not a readable JWT: {}", e.getMessage());
            return null;
        }
    }

    /** mdb says the partner exists and is active; its permissions and rules come from config. */
    private PartnerContext toPartnerContext(PartnerClientResBO partner) {
        PartnerProperties.Client config = clients.getOrDefault(partner.getClientId(), NOT_CONFIGURED);
        return new PartnerContext(partner.getClientId(), partner.getPartnerCode(),
                config.getPermissions(), config.getRules());
    }

    private static void authenticate(PartnerContext partner) {
        List<SimpleGrantedAuthority> authorities = partner.permissions().stream()
                .map(SimpleGrantedAuthority::new)
                .toList();
        SecurityContext context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(new PartnerAuthenticationToken(partner, authorities));
        SecurityContextHolder.setContext(context);
        MDC.put(MDC_CLIENT_ID, partner.clientId());
        MDC.put(MDC_PARTNER, Objects.toString(partner.partnerCode(), ""));
    }
}
