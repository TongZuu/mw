# mdb

Microservice that owns **all database access**. Other services (such as `mclaim`) do not connect to the database directly; they call mdb.

Design and package meanings: `../partner-auth-handoff.md`.

For partners, mdb holds only what can change without a release: `active` (the emergency switch), the api_key and
the callback URLs. Permissions and rules are in mclaim's config (`partner.clients`), because changing them is a
reviewed change.

## Where each file goes

- `NEW`: add the file.
- `STAND-IN`: already exists in the real project or the shared base library. The copy here is only so this code compiles; do not copy it.

```
mdb/
├── pom.xml                                     STAND-IN
├── .database/
│   └── partner_client.sql                      NEW   DDL for partner_client and partner_callback
└── src/
    ├── main/java/com/example/
    │   ├── base/                                  STAND-IN  BaseDO, AbstractBO, ResponseSuccessBO
    │   ├── mdb/
    │   │   ├── controller/
    │   │   │   └── PartnerClientController.java   NEW   lookup for mclaim + partner CRUD
    │   │   ├── domain/
    │   │   │   └── PartnerClientBO.java           NEW   extends AbstractBO<PartnerClientDO>
    │   │   ├── error/
    │   │   │   ├── ErrorNotFoundException.java    STAND-IN
    │   │   │   └── ResultException.java           STAND-IN
    │   │   ├── facade/
    │   │   │   └── PartnerClientFacade.java       NEW
    │   │   ├── repositories/
    │   │   │   ├── PartnerClientRepository.java   NEW   extends JpaRepository<PartnerClientDO, String>
    │   │   │   └── models/
    │   │   │       └── PartnerClientDO.java       NEW   @Entity, extends BaseDO; callbacks as @ElementCollection
    │   │   ├── service/
    │   │   │   └── PartnerClientService.java      NEW
    │   │   └── util/
    │   │       └── ApiKeyCipher.java              NEW   encrypts api_key before it is saved
    │   ├── GlobalControllerExceptionHandler.java  STAND-IN  (tests assume not found → 404, ResultException → 400)
    │   └── Microservice.java                      STAND-IN
    └── test/java/com/example/mdb/
        ├── controller/PartnerClientControllerTest.java
        ├── repositories/PartnerClientRepositoryTest.java   entities match the DDL
        └── service/PartnerClientServiceTest.java
```

## API

All internal (inside the cluster), not for partners. REST paths and methods; every response is a
`ResponseSuccessBO` and errors follow the project's handler (`ErrorNotFoundException`, `ResultException`).

| Method and path | Body | Does |
|---|---|---|
| `GET /api/v1/partner-clients` | | All partners |
| `GET /api/v1/partner-clients/{clientId}` | | One partner. Also mclaim's lookup |
| `POST /api/v1/partner-clients` | `{clientId, partnerCode, apiKey, active, callbackUrls}` | Create. `active` defaults to true |
| `PATCH /api/v1/partner-clients/{clientId}` | any of `{partnerCode, apiKey, active, callbackUrls}` | Only fields sent change. `callbackUrls` replaces the whole set |
| `DELETE /api/v1/partner-clients/{clientId}` | | Deletes the partner and its callbacks. To stop a partner, prefer PATCH with `active: false` |

The id in the URL wins over any id in the body.

`apiKey` is input only: mdb encrypts it with `partner.api-key-secret` (the **same value as mclaim**) and stores
`api_key_enc`. Responses carry only `apiKeyEnc`.

Checks on create and update: callback URLs must be absolute `http(s)` URLs.

Changes reach mclaim when its cache entry expires (`partner.cache.ttl`, 5 minutes by default). To stop a partner
at once, PATCH `active: false`: within that time it gets 401, without a release.
