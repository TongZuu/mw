# Partner Auth & Routing — Design Handoff

Context for implementing multi-partner support in microservice **mclaim** (Spring Boot 3), formerly called MA.

## Background

- Two services are involved:
  - **mclaim** receives API calls from partners.
  - **mdb** owns all database access. mclaim does not connect to the database directly.

- Multiple partners call mclaim through the same APIs: **PA** and **PB** for now, more later.
- Auth0 issues the JWTs. A **facade sidecar** in the same pod validates them with Auth0 and forwards requests to mclaim.
  **mclaim does not connect to Auth0** and does not verify JWT signatures.
- mclaim manages partners itself by **client_id** because:
  - Some business flows have a **callback URL** that differs per partner.
  - API paths and behavior differ slightly per partner.
- Roles are **not** managed in Auth0. mclaim keeps its own table of client → permissions.

## Decisions

1. **Authorization lives in mclaim.** A table maps client_id → partner_code, api_key, callback URLs and permissions.
2. **Permissions are codes** (e.g. `claim:create`, `policy:read`), not URL patterns in the DB.
   Endpoints are guarded with `@PreAuthorize("hasAuthority('...')")`.
3. **No `oauth2ResourceServer`.** A custom `OncePerRequestFilter` reads the client_id from the forwarded request,
   loads the partner from a cached DB lookup, and sets a `PartnerAuthenticationToken` in the `SecurityContext`.
4. **Client_id source** (pick based on what the sidecar forwards):
   - Preferred: a header such as `X-Client-Id` set by the sidecar.
   - Fallback: decode the forwarded `Authorization: Bearer` JWT **without verification** and read the `azp` claim (Nimbus `JWTParser`).
5. **One shared controller per API, separate service classes per partner** using the Strategy pattern
   (`PartnerClaimService` with `PaClaimService` / `PbClaimService`, chosen by `partnerCode` through a registry).
6. **Callbacks** use a Feign client with a dynamic base URL (`URI` as the first method parameter).
   The URL and api_key come from the DB. If PA and PB payloads differ a lot, the callback call moves into each partner's service.

## Security preconditions (must hold, since mclaim trusts forwarded identity)

- mclaim listens on localhost only: `server.address: 127.0.0.1`.
- The K8s Service targets the **sidecar port only**, never mclaim's port.
- The sidecar **strips or overwrites** any inbound identity header (`X-Client-Id`) from external callers.

## Schema

```sql
CREATE TABLE partner_client (
  client_id     VARCHAR(100) PRIMARY KEY,   -- Auth0 client id (azp)
  partner_code  VARCHAR(20)  NOT NULL,      -- 'PA', 'PB'
  api_key_enc   VARCHAR(500),               -- encrypted (AES-GCM / Jasypt / Vault), never plain text
  active        BOOLEAN NOT NULL DEFAULT TRUE
);

CREATE TABLE partner_callback (
  client_id     VARCHAR(100) REFERENCES partner_client(client_id),
  business_type VARCHAR(50),
  callback_url  VARCHAR(500) NOT NULL,
  PRIMARY KEY (client_id, business_type)
);

CREATE TABLE partner_permission (
  client_id     VARCHAR(100) REFERENCES partner_client(client_id),
  permission    VARCHAR(100),
  PRIMARY KEY (client_id, permission)
);
```

Add `role` / `role_permission` later only if the number of partners makes per-client permissions hard to manage.

## Code skeleton

```java
public record PartnerContext(String clientId, PartnerCode partnerCode,
                             boolean active, Set<String> permissions) {}

public class PartnerAuthenticationToken extends AbstractAuthenticationToken {
    private final PartnerContext partner;
    public PartnerAuthenticationToken(PartnerContext partner,
                                      Collection<? extends GrantedAuthority> authorities) {
        super(authorities);
        this.partner = partner;
        setAuthenticated(true);
    }
    @Override public Object getCredentials() { return null; }
    @Override public Object getPrincipal()   { return partner.clientId(); }
    public PartnerContext getPartner()       { return partner; }
}

@Component
@RequiredArgsConstructor
public class PartnerAuthFilter extends OncePerRequestFilter {
    private static final String CLIENT_ID_HEADER = "X-Client-Id";
    private final PartnerClientCache cache;

    @Override
    protected void doFilterInternal(HttpServletRequest req, HttpServletResponse res,
                                    FilterChain chain) throws ServletException, IOException {
        Optional.ofNullable(req.getHeader(CLIENT_ID_HEADER))
            .filter(s -> !s.isBlank())
            .flatMap(cache::find)
            .filter(PartnerContext::active)
            .ifPresent(ctx -> {
                var authorities = ctx.permissions().stream()
                    .map(SimpleGrantedAuthority::new).toList();
                SecurityContextHolder.getContext()
                    .setAuthentication(new PartnerAuthenticationToken(ctx, authorities));
                MDC.put("clientId", ctx.clientId());
                MDC.put("partner", ctx.partnerCode().name());
            });
        try {
            chain.doFilter(req, res);
        } finally {
            MDC.remove("clientId");
            MDC.remove("partner");
        }
    }
}

@Configuration
@EnableMethodSecurity
@RequiredArgsConstructor
public class SecurityConfig {
    private final PartnerAuthFilter partnerAuthFilter;

    @Bean
    SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        return http
            .csrf(AbstractHttpConfigurer::disable)
            .httpBasic(AbstractHttpConfigurer::disable)
            .formLogin(AbstractHttpConfigurer::disable)
            .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .addFilterBefore(partnerAuthFilter, AnonymousAuthenticationFilter.class)
            .authorizeHttpRequests(a -> a
                .requestMatchers("/actuator/health").permitAll()
                .anyRequest().authenticated())
            .build();
    }

    @Bean // stop Spring Boot from also registering the filter as a plain servlet filter
    FilterRegistrationBean<PartnerAuthFilter> disableAutoRegistration(PartnerAuthFilter f) {
        var reg = new FilterRegistrationBean<>(f);
        reg.setEnabled(false);
        return reg;
    }
}

public interface PartnerClaimService {
    PartnerCode code();
    ClaimResponse createClaim(ClaimRequest req, PartnerContext ctx);
}

@Component
public class PartnerClaimServiceRegistry {
    private final Map<PartnerCode, PartnerClaimService> map;
    public PartnerClaimServiceRegistry(List<PartnerClaimService> services) {
        this.map = services.stream()
            .collect(Collectors.toMap(PartnerClaimService::code, s -> s));
    }
    public PartnerClaimService get(PartnerCode code) {
        return Optional.ofNullable(map.get(code))
            .orElseThrow(() -> new IllegalStateException("No service for " + code));
    }
}

@RestController
@RequestMapping("/api/v1/claims")
@RequiredArgsConstructor
public class ClaimController {
    private final PartnerClaimServiceRegistry registry;

    @PostMapping
    @PreAuthorize("hasAuthority('claim:create')")
    public ClaimResponse create(@RequestBody ClaimRequest req, PartnerAuthenticationToken auth) {
        var ctx = auth.getPartner();
        return registry.get(ctx.partnerCode()).createClaim(req, ctx);
    }
}

@FeignClient(name = "partnerCallback", url = "http://placeholder")
public interface PartnerCallbackClient {
    @PostMapping
    void notify(URI baseUrl, @RequestHeader("x-api-key") String apiKey,
                @RequestBody CallbackPayload payload);
}
```

## Behavior

- Unknown or inactive client → no authentication is set → **401** (from `anyRequest().authenticated()`).
- Known client without the permission → **403** (from `@PreAuthorize`).
- `PartnerClientCache`: JPA + Caffeine, TTL of about 5–10 minutes, plus a way to evict on demand.

## Still to do

- [ ] Confirm what the sidecar forwards: an `X-Client-Id` header or the original Bearer JWT.
- [ ] Confirm the sidecar strips inbound identity headers.
- [ ] Implement `PartnerClientCache` (JPA entities + Caffeine).
  Since mdb owns the database, the entities go in mdb and mclaim calls mdb, caching the result with Caffeine. To confirm.
- [ ] Decide where the api_key is decrypted: in mdb or in mclaim.
- [ ] Choose api_key encryption (Jasypt vs AES-GCM with a key from Vault/KMS).
- [ ] Tests: filter sets the right authorities, 401 for unknown/inactive, 403 for a missing permission, registry routes PA/PB correctly.
