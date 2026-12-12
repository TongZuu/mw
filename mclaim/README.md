# mclaim

Microservice that receives API calls from partners (PA, PB, and more later).
It was called **MA** in earlier notes.

Requests arrive through the facade sidecar in the same pod, which validates the Auth0 JWT.
mclaim does not connect to Auth0 and does not access the database directly: partner data comes from `mdb`.

Design and package meanings: `../partner-auth-handoff.md`.

## Where each class goes

`NEW` is a file to add, `CHANGE` is an existing file to edit. Folders without a mark are existing ones left as they are.

```
mclaim/
├── .kubernetes/
├── logs/
└── src/
    ├── main/
    │   ├── java/com/example/
    │   │   ├── common/
    │   │   ├── configuration/
    │   │   │   └── SecurityConfig.java                  NEW   filter chain, @EnableMethodSecurity
    │   │   ├── mclaim/
    │   │   │   ├── aop/
    │   │   │   ├── constant/
    │   │   │   │   ├── PartnerCode.java                 NEW   enum PA, PB
    │   │   │   │   └── Permission.java                  NEW   permission codes, e.g. "claim:create"
    │   │   │   ├── controller/
    │   │   │   │   └── ClaimController.java             CHANGE add @PreAuthorize, take the partner
    │   │   │   ├── domain/                                     API models (existing)
    │   │   │   ├── error/
    │   │   │   │   └── PartnerNotSupportedException.java NEW  no service for a partner code
    │   │   │   ├── facade/
    │   │   │   │   └── ClaimFacade.java                 NEW   picks the partner's service
    │   │   │   ├── intf/
    │   │   │   │   ├── MdbPartnerClient.java            NEW   Feign: get a partner from mdb
    │   │   │   │   ├── PartnerCallbackClient.java       NEW   Feign: callback with a dynamic URL
    │   │   │   │   └── domain/
    │   │   │   │       ├── PartnerClientResBO.java      NEW   partner as mdb returns it
    │   │   │   │       └── CallbackReqBO.java           NEW   callback payload
    │   │   │   ├── properties/
    │   │   │   │   └── PartnerCacheProperties.java      NEW   cache TTL and size
    │   │   │   ├── security/                            NEW package
    │   │   │   │   ├── PartnerAuthFilter.java           NEW   reads client_id, sets the authentication
    │   │   │   │   ├── PartnerAuthenticationToken.java  NEW
    │   │   │   │   ├── PartnerAuthEntryPoint.java       NEW   401 body in the usual error format
    │   │   │   │   └── PartnerContext.java              NEW   record: clientId, partnerCode, permissions
    │   │   │   ├── service/
    │   │   │   │   ├── PartnerClientCacheService.java   NEW   calls mdb, caches with Caffeine
    │   │   │   │   ├── PartnerCallbackService.java      NEW   sends callbacks
    │   │   │   │   └── claim/
    │   │   │   │       ├── PartnerClaimService.java     NEW   interface (strategy)
    │   │   │   │       ├── PartnerClaimServiceRegistry.java NEW
    │   │   │   │       ├── PaClaimService.java          NEW
    │   │   │   │       └── PbClaimService.java          NEW
    │   │   │   └── utilities/
    │   │   ├── utilities/
    │   │   ├── GlobalControllerExceptionHandler.java    CHANGE AccessDeniedException → 403
    │   │   └── Microservice.java                        CHANGE @EnableFeignClients, if missing
    │   └── resources/
    │       └── application.yml                          CHANGE server.address, mdb URL, cache
    └── test/
```

The strategy interface `PartnerClaimService` sits in `service`, not `intf`, because `intf` is for Feign clients.
