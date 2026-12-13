# mdb

Microservice that owns **all database access**. Other services (such as `mclaim`) do not connect to the database directly; they call mdb.

Design and package meanings: `../partner-auth-handoff.md`.

## Where each file goes

- `NEW`: add the file.
- `STAND-IN`: already exists in the real project or the shared base library. The copy here is only so this code compiles; do not copy it.

```
mdb/
├── pom.xml                                     STAND-IN
├── .database/
│   └── partner_client.sql                      NEW   DDL for permission, partner_client, partner_callback, partner_flow,
│                                                     partner_permission + the permission codes
└── src/
    ├── main/java/com/example/
    │   ├── base/                                  STAND-IN  BaseDO, AbstractBO, ResponseSuccessBO
    │   ├── mdb/
    │   │   ├── controller/
    │   │   │   ├── PartnerClientController.java   NEW   lookup for mclaim + partner CRUD
    │   │   │   └── PermissionController.java      NEW   permission CRUD
    │   │   ├── domain/
    │   │   │   ├── PartnerClientBO.java           NEW   extends AbstractBO<PartnerClientDO>
    │   │   │   └── PermissionBO.java              NEW   extends AbstractBO<PermissionDO>
    │   │   ├── error/
    │   │   │   ├── ErrorNotFoundException.java    STAND-IN
    │   │   │   └── ResultException.java           STAND-IN
    │   │   ├── facade/
    │   │   │   ├── PartnerClientFacade.java       NEW
    │   │   │   └── PermissionFacade.java          NEW
    │   │   ├── repositories/
    │   │   │   ├── PartnerClientRepository.java   NEW   extends JpaRepository<PartnerClientDO, String>
    │   │   │   ├── PermissionRepository.java      NEW   extends JpaRepository<PermissionDO, String>
    │   │   │   └── models/
    │   │   │       ├── PartnerClientDO.java       NEW   @Entity, extends BaseDO; permissions and callbacks
    │   │   │       │                                    as @ElementCollection
    │   │   │       └── PermissionDO.java          NEW   @Entity, extends BaseDO
    │   │   ├── service/
    │   │   │   ├── PartnerClientService.java      NEW
    │   │   │   └── PermissionService.java         NEW
    │   │   └── util/
    │   │       └── ApiKeyCipher.java              NEW   encrypts api_key before it is saved
    │   ├── GlobalControllerExceptionHandler.java  STAND-IN  (tests assume not found → 404, ResultException → 400)
    │   └── Microservice.java                      STAND-IN
    └── test/java/com/example/mdb/
        ├── controller/PartnerClientControllerTest.java
        ├── controller/PermissionControllerTest.java
        ├── repositories/PartnerClientRepositoryTest.java   entities match the DDL
        ├── service/PartnerClientServiceTest.java
        └── service/PermissionServiceTest.java
```

## API

All internal (inside the cluster), not for partners. REST paths and methods; every response is a
`ResponseSuccessBO` and errors follow the project's handler (`ErrorNotFoundException`, `ResultException`).

| Method and path | Body | Does |
|---|---|---|
| `GET /api/v1/partner-clients` | | All partners |
| `GET /api/v1/partner-clients/{clientId}` | | One partner. Also mclaim's lookup |
| `POST /api/v1/partner-clients` | `{clientId, partnerCode, apiKey, active, permissions, callbackUrls, flows}` | Create. `active` defaults to true |
| `PATCH /api/v1/partner-clients/{clientId}` | any of `{partnerCode, apiKey, active, permissions, callbackUrls, flows}` | Only fields sent change. `permissions`, `callbackUrls` and `flows` replace the whole set |
| `DELETE /api/v1/partner-clients/{clientId}` | | Deletes the partner and its rows. To stop a partner, prefer PATCH with `active: false` |
| `GET /api/v1/permissions` | | All permission codes |
| `GET /api/v1/permissions/{code}` | | One code, e.g. `/api/v1/permissions/claim:create` |
| `POST /api/v1/permissions` | `{code, description}` | Create |
| `PATCH /api/v1/permissions/{code}` | `{description}` | Only the description changes |
| `DELETE /api/v1/permissions/{code}` | | Refused while a partner still has it |

The id in the URL wins over any id in the body.

`apiKey` is input only: mdb encrypts it with `partner.api-key-secret` (the **same value as mclaim**) and stores
`api_key_enc`. Responses carry only `apiKeyEnc`.

Checks on create and update: permission codes must exist in `permission`; callback URLs must be absolute `http(s)` URLs.

Changes reach mclaim when its cache entry expires (`partner.cache.ttl`, 5 minutes by default).
