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
- Roles are **not** managed in Auth0. mclaim keeps its own client → permissions mapping (in its config).

## Project layout

Both services use the same package layout. This repo uses neutral names:
replace `com.example` with the real base package, `mclaim` with the real claim-service package
and `mdb` with the real db-service package.

| Package | Holds |
|---|---|
| `controller` | REST controllers |
| `domain` | Models for the service's own API (request and response) |
| `facade` | The layer between controller and service (assumed: controller → facade → service) |
| `intf` | Feign clients (mclaim) |
| `intf/domain` | Models for the Feign clients (mclaim) |
| `service` | Business logic. Calls other microservices or gets data from mdb |
| `repositories` | Interfaces that extend `JpaRepository` (mdb) |
| `repositories/models` | JPA entities (mdb). Names end in `DO` and extend `BaseDO` |
| `domain` (mdb) | BOs named `XxxBO`, extending `AbstractBO<XxxDO>` and filled with `populateFromDO` |
| `constant`, `error`, `properties`, `aop`, `utilities`, `configuration` | What the names say |
| `security` | **New in mclaim**: the auth filter classes, since no existing package fits |

Where each new class goes: `mclaim/README.md` and `mdb/README.md`.

## Decisions

1. **Authorization lives in mclaim.** What changes without a release lives in mdb: whether a partner exists and is
   active (the emergency switch), its api_key and callback URLs. What changes only with a contract change lives in
   mclaim's config (`partner.clients`, from the K8s ConfigMap): its permissions and rules. See `mclaim/README.md`.
2. **Permissions are codes** (e.g. `create-claim`, `get-policy`), not URL patterns in the DB.
   One per API, named after the API (e.g. `check-eligible`), not grouped by resource: the APIs are designed
   by use case. Endpoints are guarded with `@PreAuthorize("@partnerPermission.has('...')")`, which
   `partner.permission-check-enabled` can switch off.
3. **No `oauth2ResourceServer`.** A custom `OncePerRequestFilter` reads the client_id from the forwarded request,
   loads the partner from mdb (cached in mclaim), and sets a `PartnerAuthenticationToken` in the `SecurityContext`.
4. **Client_id source** is a setting, `partner.client-id-source`, and only that one source is read:
   - `HEADER` (default): the `X-Client-Id` header set by the sidecar.
   - `BEARER_JWT`: decode the forwarded `Authorization: Bearer` JWT **without verification** and read the `azp` claim (Nimbus `JWTParser`).

   There is no fallback from one to the other. With a fallback, if the sidecar forwards the JWT but does not
   strip `X-Client-Id`, a caller could set that header and pass as another partner.

   **Requests with no client_id** are the partner in `partner.default-client-id`, if set. This exists for PA,
   which called mclaim before client_ids existed and sends none until its side is built; it uses a placeholder
   client_id (`pa-legacy`) in mdb and config. A client_id that is sent but unknown still gets 401. Remove the
   setting once PA sends its real client_id (steps in `mclaim/README.md`).
5. **One shared controller per API; logic chosen by rule, not by partner name.** Rule classes are named after
   what they do (`StandardClaimRule`, `WithDocumentClaimRule`). `partner.clients[client_id].rules` in mclaim's config
   says which rule each partner uses per API; an API not listed uses `STANDARD`. Config, not a table: adding a
   partner is a big change anyway, so it goes through review and a rollout, and mclaim checks at startup that
   every permission, API and rule name in it has code. No code names a partner.
6. **Callbacks** use a Feign client with a dynamic base URL (`URI` as the first method parameter).
   The URL and api_key come from mdb. If payloads differ a lot between partners, the callback call moves into the rules.

## Security preconditions (must hold, since mclaim trusts forwarded identity)

- mclaim listens on localhost only: `server.address: 127.0.0.1`.
- The K8s Service targets the **sidecar port only**, never mclaim's port.
- The sidecar **strips or overwrites** any inbound identity header (`X-Client-Id`) from external callers.

## Schema

Full DDL: `mdb/.database/partner_client.sql`. Two tables:

- `partner_client` (client_id, partner_code, api_key_enc, active). partner_code is a label for logs only.
- `partner_callback` (client_id, business_type, callback_url).

Both are managed through mdb's CRUD API (see `mdb/README.md`). mdb encrypts the api_key on save;
mclaim decrypts it for callbacks. Both use the same `partner.api-key-secret`.

Permissions and rules are not in the database: see decision 1.

## Code skeleton

An early sketch. The current code is in `mclaim/` and differs: no PartnerCode enum, rules instead of
per-partner services, permissions from config, PartnerContextHolder instead of a partner parameter, and
@partnerPermission.has(...).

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
    private final PartnerClientCacheService cache;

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
    @PreAuthorize("hasAuthority('create-claim')")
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
- `PartnerClientCacheService` (mclaim) calls mdb through the Feign client `MdbPartnerClient`
  and caches the result in Caffeine for about 5–10 minutes, with a method to evict on demand.
  A 404 from mdb means "no such partner" → no authentication → 401.
- **Watch `GlobalControllerExceptionHandler`.** `@PreAuthorize` throws `AccessDeniedException` while the
  controller method is being called, so a catch-all `@ExceptionHandler(Exception.class)` catches it and returns
  its generic error instead of 403. Add a handler for `AccessDeniedException` that returns 403.
- The 401 comes from the security filter chain, before any controller runs, so `GlobalControllerExceptionHandler`
  never sees it. To return the same error body as other errors, register an `AuthenticationEntryPoint`
  (`PartnerAuthEntryPoint`).

## Still to do

- [ ] Confirm what the sidecar forwards: an `X-Client-Id` header or the original Bearer JWT.
- [ ] Confirm the sidecar strips inbound identity headers.
- [x] mdb: entity, repository, service and an internal endpoint that returns a partner by client_id.
- [x] mclaim: `PartnerClientCacheService` (Feign client to mdb + Caffeine).
- [ ] Confirm what `facade` is for (assumed: controller → facade → service).
- [x] api_key is decrypted in mclaim (`ApiKeyCipher`, AES-256-GCM, key from `partner.api-key-secret`).
      mdb only stores and returns the encrypted value. Swap the class if Jasypt or Vault is chosen instead.
- [ ] Check that nothing calls mclaim directly (not through the sidecar) before setting `server.address: 127.0.0.1`.
- [x] Tests: filter sets the right authorities, 401 for unknown/inactive, 403 for a missing permission, each partner gets the rule set in partner.clients (STANDARD when none), unknown names stop startup.
