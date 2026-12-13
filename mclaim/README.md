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
    │   │   │   │   ├── PartnerCode.java             NEW       enum PA, PB
    │   │   │   │   ├── Permission.java              NEW       permission codes, e.g. "claim:create"
    │   │   │   │   ├── BusinessType.java            NEW       callback flows, e.g. CLAIM_STATUS
    │   │   │   │   └── ClientIdSource.java          NEW       HEADER or BEARER_JWT
    │   │   │   ├── controller/
    │   │   │   │   └── ClaimController.java         CHANGE    add @PreAuthorize; no partner param
    │   │   │   ├── domain/
    │   │   │   │   ├── ClaimReqBO.java              STAND-IN  existing API models
    │   │   │   │   └── ClaimResBO.java              STAND-IN
    │   │   │   ├── error/
    │   │   │   │   └── PartnerNotSupportedException.java NEW
    │   │   │   ├── facade/
    │   │   │   │   └── ClaimFacade.java             NEW       picks the partner's service
    │   │   │   ├── intf/
    │   │   │   │   ├── MdbPartnerClient.java        NEW       Feign: get a partner from mdb
    │   │   │   │   ├── PartnerCallbackClient.java   NEW       Feign: callback with a dynamic URL
    │   │   │   │   └── domain/
    │   │   │   │       ├── PartnerClientResBO.java  NEW       partner as mdb returns it
    │   │   │   │       └── CallbackReqBO.java       NEW       callback payload (example fields)
    │   │   │   ├── properties/
    │   │   │   │   └── PartnerProperties.java       NEW       client-id source, api key secret, cache
    │   │   │   ├── security/                        NEW package
    │   │   │   │   ├── PartnerAuthFilter.java       NEW       reads client_id, sets the authentication
    │   │   │   │   ├── PartnerAuthenticationToken.java NEW
    │   │   │   │   ├── PartnerAuthEntryPoint.java   NEW       401 body
    │   │   │   │   └── PartnerContext.java          NEW       record: clientId, partnerCode, permissions
    │   │   │   │   ├── PartnerContextHolder.java    NEW       current partner of the request
    │   │   │   │   ├── PartnerPermissionChecker.java NEW      @partnerPermission.has(...), can be switched off
    │   │   │   ├── service/
    │   │   │   │   ├── PartnerClientCacheService.java NEW     calls mdb, caches with Caffeine
    │   │   │   │   ├── PartnerCallbackService.java  NEW       sends callbacks
    │   │   │   │   └── claim/
    │   │   │   │       ├── PartnerClaimService.java NEW       interface (strategy)
    │   │   │   │       ├── PartnerClaimServiceRegistry.java NEW
    │   │   │   │       ├── PaClaimService.java      NEW
    │   │   │   │       └── PbClaimService.java      NEW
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
        ├── service/claim/PartnerClaimServiceRegistryTest.java  PA/PB routing
        └── utilities/ApiKeyCipherTest.java
```

The strategy interface `PartnerClaimService` sits in `service`, not `intf`, because `intf` is for Feign clients.

## Adding a partner

1. Add its code to `PartnerCode`.
2. Add a service class per API, e.g. `PcClaimService implements PartnerClaimService`.
3. Insert its rows in mdb (`partner_client`, `partner_permission`, `partner_callback`).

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
