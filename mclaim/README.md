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
    │   │   │   │   ├── Permission.java              NEW       permission codes, e.g. "claim:create"
    │   │   │   │   ├── BusinessType.java            NEW       callback flows, e.g. CLAIM_STATUS
    │   │   │   │   └── ClientIdSource.java          NEW       HEADER or BEARER_JWT
    │   │   │   ├── controller/
    │   │   │   │   └── ClaimController.java         CHANGE    add @PreAuthorize; no partner param
    │   │   │   ├── domain/
    │   │   │   │   ├── ClaimReqBO.java              STAND-IN  existing API models
    │   │   │   │   └── ClaimResBO.java              STAND-IN
    │   │   │   ├── error/
    │   │   │   │   └── FlowNotFoundException.java   NEW       flow name with no class (startup check stops it first)
    │   │   │   ├── facade/
    │   │   │   │   └── ClaimFacade.java             NEW       picks the partner's CLAIM flow
    │   │   │   ├── flow/                            NEW package
    │   │   │   │   ├── Flow.java                    NEW       flowName(); STANDARD
    │   │   │   │   ├── FlowApi.java                 NEW       API names in partner.flows, e.g. CLAIM
    │   │   │   │   ├── FlowConfigValidator.java     NEW       stops startup on unknown API or flow name
    │   │   │   │   └── FlowRegistry.java            NEW       base: flow by name, checked at startup
    │   │   │   ├── intf/
    │   │   │   │   ├── MdbPartnerClient.java        NEW       Feign: get a partner from mdb
    │   │   │   │   ├── PartnerCallbackClient.java   NEW       Feign: callback with a dynamic URL
    │   │   │   │   └── domain/
    │   │   │   │       ├── PartnerClientResBO.java  NEW       partner as mdb returns it
    │   │   │   │       └── CallbackReqBO.java       NEW       callback payload (example fields)
    │   │   │   ├── properties/
    │   │   │   │   └── PartnerProperties.java       NEW       client-id source, permission switch, flows, api key secret, cache
    │   │   │   ├── security/                        NEW package
    │   │   │   │   ├── PartnerAuthFilter.java       NEW       reads client_id, sets the authentication
    │   │   │   │   ├── PartnerAuthenticationToken.java NEW
    │   │   │   │   ├── PartnerAuthEntryPoint.java   NEW       401 body
    │   │   │   │   ├── PartnerContext.java          NEW       record: clientId, partnerCode, permissions, flows
    │   │   │   │   ├── PartnerContextHolder.java    NEW       current partner of the request
    │   │   │   │   └── PartnerPermissionChecker.java NEW      @partnerPermission.has(...), can be switched off
    │   │   │   ├── service/
    │   │   │   │   ├── PartnerClientCacheService.java NEW     calls mdb, caches with Caffeine
    │   │   │   │   ├── PartnerCallbackService.java  NEW       sends callbacks
    │   │   │   │   └── claim/
    │   │   │   │       ├── ClaimFlow.java           NEW       interface: one way to create a claim
    │   │   │   │       ├── ClaimFlowRegistry.java   NEW       the claim flows by name
    │   │   │   │       ├── StandardClaimFlow.java   NEW       flow of partners with no setting
    │   │   │   │       └── WithDocumentClaimFlow.java NEW    EXAMPLE second flow
    │   │   │   └── utilities/
    │   │   │       └── ApiKeyCipher.java            NEW       AES-GCM for api_key_enc
    │   │   ├── GlobalControllerExceptionHandler.java CHANGE   add the AccessDeniedException → 403 method
    │   │   └── Microservice.java                    STAND-IN
    │   └── resources/
    │       └── application.yml                      CHANGE    merge in the new settings
    └── test/java/com/example/mclaim/
        ├── controller/ClaimControllerSecurityTest.java      401 / 403 / 200 with the permission check on
        ├── controller/ClaimControllerPermissionOffTest.java  check off: any known, active partner passes
        ├── security/PartnerAuthFilterTest.java              header mode, JWT mode, unknown, inactive
        ├── security/PartnerContextHolderTest.java
        ├── service/PartnerClientCacheServiceTest.java       cache, evict, 404 from mdb
        ├── service/PartnerCallbackServiceTest.java
        ├── facade/ClaimFacadeTest.java                      flow from partner.flows, STANDARD by default
        ├── flow/FlowConfigValidatorTest.java                unknown API or flow name stops startup
        ├── properties/PartnerPropertiesFlowsBindingTest.java  "[...]" keys keep case and "_"
        ├── service/claim/ClaimFlowRegistryTest.java         unknown flow fails; startup checks
        └── utilities/ApiKeyCipherTest.java
```

Flow interfaces such as `ClaimFlow` sit in `service`, not `intf`, because `intf` is for Feign clients.

## Adding a partner

No code names a partner. Logic is picked by **flow**, set per partner and API in `partner.flows`
(application.yml, from the K8s ConfigMap). Adding a partner is a reviewed change: data in mdb, flows in config.

1. Create the partner through mdb's CRUD:

   ```
   POST /api/v1/partner-clients
   {"clientId": "aBcD1234clientIdOfPc", "partnerCode": "PC", "apiKey": "...",
    "permissions": ["claim:create"],
    "callbackUrls": {"CLAIM_STATUS": "https://pc.example.com/claim-status"}}
   ```

2. Only if the partner does not use `STANDARD` for some API, add it to `partner.flows` and roll out mclaim:

   ```yaml
   partner:
     flows:
       "[aBcD1234clientIdOfPc]":
         "[CLAIM]": WITH_DOCUMENT
   ```

   Keep the `"[...]"`: without them Spring drops `_` and other characters from map keys.

At startup, `FlowConfigValidator` stops mclaim if an API or flow name in `partner.flows` has no class, so a typo
fails the rollout, not the partner's requests. It cannot check client_ids: a wrong one means that partner silently
uses `STANDARD`, so compare them with mdb when reviewing.

**The partner needs behaviour no flow has yet:** add a flow named after the behaviour, not the partner, e.g.
`WithDocumentClaimFlow implements ClaimFlow` with `flowName()` = `"WITH_DOCUMENT"`, and put the code and the
`partner.flows` entry in the same release. Other partners can use the flow later too.

**A new API whose logic differs between partners:** add its name to `FlowApi`, an interface `XxxFlow extends Flow`,
`XxxFlowRegistry extends FlowRegistry<XxxFlow>` (three lines, like `ClaimFlowRegistry`), and a `STANDARD` flow;
mclaim refuses to start without it.

## Getting the current partner

Methods do not take `clientId` or `PartnerContext` as a parameter. Inside a partner request, anywhere below the
controller:

```java
PartnerContext partner = PartnerContextHolder.current();      // clientId, partnerCode, permissions
String clientId = PartnerContextHolder.currentClientId();
```

It works only on the request's thread. Code that runs outside the request (scheduler, batch, event listener,
`@Async`, `CompletableFuture`) has no partner there and gets an `IllegalStateException`: pass the clientId to it
explicitly, e.g. `partnerCallbackService.sendCallback(clientId, BusinessType.CLAIM_STATUS, payload)`, with the
clientId stored with the claim when it was created.

## Permission check on or off

Endpoints use `@PreAuthorize("@partnerPermission.has('" + Permission.CLAIM_CREATE + "')")`.
`partner.permission-check-enabled` decides what that does:

| Setting | Known, active partner | Unknown or inactive partner |
|---|---|---|
| `false` (application.yml for now) | Passes every API, with or without permissions | 401 |
| `true` (the default in code) | Passes only APIs whose permission it has, 403 otherwise | 401 |

So the annotations can be added now; turn the check on once `partner_permission` is filled in.
