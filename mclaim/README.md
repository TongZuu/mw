# mclaim

Microservice that receives API calls from partners (PA, PB, and more later).
It was called **MA** in earlier notes.

Requests arrive through the facade sidecar in the same pod, which validates the Auth0 JWT.
mclaim does not connect to Auth0 and does not access the database directly: partner data comes from `mdb`.

Design and package meanings: `../partner-auth-handoff.md`.

## Where each file goes

- `NEW`: add the file.
- `CHANGE`: edit the existing file. The copy here shows the result, or only the part to add.
- `STAND-IN`: already exists in the real project. The copy here is only so this code compiles; do not copy it.

```
mclaim/
├── pom.xml                                          STAND-IN  lists the dependencies to add
└── src/
    ├── main/
    │   ├── java/com/example/
    │   │   ├── base/domain/ResponseSuccessBO.java       STAND-IN  mdb's responses are wrapped in it
    │   │   ├── configuration/
    │   │   │   ├── SecurityConfig.java              NEW       filter chain, @EnableMethodSecurity
    │   │   │   └── FeignConfig.java                 STAND-IN  @EnableFeignClients
    │   │   ├── mclaim/
    │   │   │   ├── constant/
    │   │   │   │   ├── Permission.java              NEW       permission codes, e.g. "create-claim"; all()
    │   │   │   │   ├── BusinessType.java            NEW       callback flows, e.g. CLAIM_STATUS
    │   │   │   │   └── ClientIdSource.java          NEW       HEADER or BEARER_JWT
    │   │   │   ├── controller/
    │   │   │   │   └── ClaimController.java         CHANGE    add @PreAuthorize; no partner param
    │   │   │   ├── domain/
    │   │   │   │   ├── ClaimReqBO.java              STAND-IN  existing API models
    │   │   │   │   └── ClaimResBO.java              STAND-IN
    │   │   │   ├── error/
    │   │   │   │   └── RuleNotFoundException.java   NEW       rule name with no class (startup check stops it first)
    │   │   │   ├── facade/
    │   │   │   │   └── ClaimFacade.java             NEW       claimRuleRegistry.forCurrentPartner()
    │   │   │   ├── intf/
    │   │   │   │   ├── MdbPartnerClient.java        NEW       Feign: get a partner from mdb
    │   │   │   │   ├── PartnerCallbackClient.java   NEW       Feign: callback with a dynamic URL
    │   │   │   │   └── domain/
    │   │   │   │       ├── PartnerClientResBO.java  NEW       partner as mdb returns it (active, api key, callbacks)
    │   │   │   │       └── CallbackReqBO.java       NEW       callback payload (example fields)
    │   │   │   ├── properties/
    │   │   │   │   ├── PartnerConfigValidator.java  NEW       stops startup on unknown permission, API or rule
    │   │   │   │   └── PartnerProperties.java       NEW       client-id source, default client, permission switch, clients, ...
    │   │   │   ├── security/                        NEW package
    │   │   │   │   ├── PartnerAuthFilter.java       NEW       reads client_id, sets the authentication
    │   │   │   │   ├── PartnerAuthenticationToken.java NEW
    │   │   │   │   ├── PartnerAuthEntryPoint.java   NEW       401 body
    │   │   │   │   ├── PartnerContext.java          NEW       record: clientId, partnerCode, permissions, rules
    │   │   │   │   ├── PartnerContextHolder.java    NEW       current partner of the request
    │   │   │   │   └── PartnerPermissionChecker.java NEW      @partnerPermission.has(...), can be switched off
    │   │   │   ├── service/
    │   │   │   │   ├── PartnerClientCacheService.java NEW     calls mdb, caches with Caffeine
    │   │   │   │   ├── PartnerCallbackService.java  NEW       sends callbacks
    │   │   │   │   └── claim/
    │   │   │   │       ├── ClaimRule.java           NEW       interface: one way to create a claim
    │   │   │   │       ├── ClaimRuleRegistry.java   NEW       the claim rules by name
    │   │   │   │       ├── StandardClaimRule.java   NEW       rule of partners with no setting
    │   │   │   │       └── WithDocumentClaimRule.java NEW    EXAMPLE second rule
    │   │   │   ├── rule/                            NEW package
    │   │   │   │   ├── Rule.java                    NEW       ruleName(); STANDARD
    │   │   │   │   ├── RuleApi.java                 NEW       API names used in rules, e.g. CLAIM
    │   │   │   │   └── RuleRegistry.java            NEW       base: rule by name, checked at startup
    │   │   │   └── utilities/
    │   │   │       └── ApiKeyCipher.java            NEW       AES-GCM for api_key_enc
    │   │   ├── GlobalControllerExceptionHandler.java CHANGE   add the AccessDeniedException → 403 method
    │   │   └── Microservice.java                    STAND-IN
    │   └── resources/
    │       └── application.yml                      CHANGE    merge in the new settings
    └── test/java/com/example/mclaim/
        ├── controller/ClaimControllerSecurityTest.java      401 / 403 / 200 with the permission check on
        ├── controller/ClaimControllerPermissionOffTest.java  check off: any known, active partner passes
        ├── controller/ClaimControllerDefaultPartnerTest.java  no client_id → partner.default-client-id
        ├── security/PartnerAuthFilterTest.java              header mode, JWT mode, unknown, inactive
        ├── security/PartnerContextHolderTest.java
        ├── service/PartnerClientCacheServiceTest.java       cache, evict, 404 from mdb
        ├── service/PartnerCallbackServiceTest.java
        ├── facade/ClaimFacadeTest.java                      rule from config, STANDARD by default
        ├── properties/PartnerConfigValidatorTest.java       unknown permission, API or rule stops startup
        ├── properties/PartnerPropertiesClientsBindingTest.java  "[...]" keys keep case and "_"
        ├── service/claim/ClaimRuleRegistryTest.java         unknown rule fails; startup checks
        └── utilities/ApiKeyCipherTest.java
```

Rule interfaces such as `ClaimRule` sit in `service`, not `intf`, because `intf` is for Feign clients.


## Where partner settings live

| What | Where | Why |
|---|---|---|
| Exists, `active` | mdb `partner_client` | Emergency switch: `PATCH active: false` gives 401 within `partner.cache.ttl`, no release |
| api_key, callback URLs | mdb | api_key must be encrypted, never in a ConfigMap |
| Permissions, rules | `partner.clients` in application.yml (K8s ConfigMap) | Changed only with a contract change: reviewed in git, checked at startup |

```yaml
partner:
  clients:
    "[aBcD1234clientIdOfPa]":
      permissions: [create-claim, get-policy]
    "[eFgH5678clientIdOfPb]":
      permissions: [create-claim]
      rules:
        "[CLAIM]": WITH_DOCUMENT
```

- **permissions**: codes from `Permission`, one per API, named after what the API lets a partner do.
- **rules**: `api → rule name`. An API not listed uses `STANDARD`, so list only the exceptions.
- Keep the `"[...]"` on map keys: without them Spring drops `_` and other characters, and Auth0 client_ids are
  mixed case.

At startup, `PartnerConfigValidator` stops mclaim on a permission, API or rule name that has no code, listing every
problem, so a typo fails the rollout instead of a partner's requests. It cannot check client_ids: a client_id that
is in mdb but not here gets no permissions and `STANDARD` rules, so compare client_ids with mdb when reviewing.

Permission decides **whether** a partner may call an API (403 otherwise); a rule decides **how** that API works for
it. Never pick logic by permission.

## A partner without a client_id (PA for now)

PA called mclaim before client_ids existed and sends none until its side is built. `partner.default-client-id`
makes every request **with no client_id** that partner, so PA keeps working with no code that names it:

1. Create PA in mdb with a placeholder client_id, e.g. `pa-legacy` (`POST /api/v1/partner-clients`).
2. Set `partner.default-client-id: pa-legacy` and list `"[pa-legacy]"` under `partner.clients` with PA's
   permissions and rules. Startup fails if the default is not listed there.

| Request | Result |
|---|---|
| No client_id | PA (`pa-legacy`), with its permissions and rules |
| A client_id mdb knows, e.g. PB's | That partner; the default is not used |
| A client_id mdb does not know | 401; never falls back to PA |
| No client_id, but `pa-legacy` is inactive in mdb | 401 |

**Risk while it is on:** any request that reaches mclaim without a client_id is treated as PA, for example a
new partner whose client_id is missing by mistake. The sidecar must still reject calls without a valid token.
mclaim logs a warning at startup while the default is set.

**When PA sends its real client_id:** create PA in mdb under the real id (a client_id cannot be renamed),
rename `"[pa-legacy]"` in `partner.clients`, remove `partner.default-client-id`, roll out, then delete
`pa-legacy` from mdb. From then on, a request without a client_id gets 401.

## Adding a partner

No code names a partner, and adding one is a reviewed change.

1. Create it in mdb:

   ```
   POST /api/v1/partner-clients
   {"clientId": "aBcD1234clientIdOfPc", "partnerCode": "PC", "apiKey": "...",
    "callbackUrls": {"CLAIM_STATUS": "https://pc.example.com/claim-status"}}
   ```

2. Add it to `partner.clients` with its permissions, and rules if it does not use `STANDARD` everywhere.
   Roll out mclaim.

**The partner needs behaviour no rule has yet:** add a rule named after the behaviour, not the partner, e.g.
`WithDocumentClaimRule implements ClaimRule` with `ruleName()` = `"WITH_DOCUMENT"`, and ship the code and the
`partner.clients` entry in the same release. Other partners can use the rule later too.

**A new API:** add its permission to `Permission`, named after the API (`/checkEligible` → `CHECK_ELIGIBLE =
"check-eligible"`), and `@PreAuthorize` on the endpoint. If its logic differs
between partners, also add its name to `RuleApi`, an interface `XxxRule extends Rule`,
`XxxRuleRegistry extends RuleRegistry<XxxRule>` (three lines, like `ClaimRuleRegistry`) and a `STANDARD` rule;
mclaim refuses to start without it. The facade then calls `xxxRuleRegistry.forCurrentPartner().method(...)`:
the API name is written only once, in the registry.

## Getting the current partner

Methods do not take `clientId` or `PartnerContext` as a parameter. Inside a partner request, anywhere below the
controller:

```java
PartnerContext partner = PartnerContextHolder.current();      // clientId, partnerCode, permissions, rules
String clientId = PartnerContextHolder.currentClientId();
```

It works only on the request's thread. Code that runs outside the request (scheduler, batch, event listener,
`@Async`, `CompletableFuture`) has no partner there and gets an `IllegalStateException`: pass the clientId to it
explicitly, e.g. `partnerCallbackService.sendCallback(clientId, BusinessType.CLAIM_STATUS, payload)`, with the
clientId stored with the claim when it was created.

## Permission check on or off

Endpoints use `@PreAuthorize("@partnerPermission.has('" + Permission.CREATE_CLAIM + "')")`.
`partner.permission-check-enabled` decides what that does:

| Setting | Known, active partner | Unknown or inactive partner |
|---|---|---|
| `false` (application.yml for now) | Passes every API, with or without permissions | 401 |
| `true` (the default in code) | Passes only APIs whose permission it has in `partner.clients`, 403 otherwise | 401 |

So the annotations can be added now; turn the check on once every partner has its permissions in `partner.clients`.
