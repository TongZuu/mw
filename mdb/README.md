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
│   └── partner_client.sql                      NEW   DDL for permission, partner_client, partner_callback,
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
        ├── repositories/PartnerClientRepositoryTest.java   entities match the DDL
        ├── service/PartnerClientServiceTest.java
        └── service/PermissionServiceTest.java
```

## API

All internal (inside the cluster), not for partners. Every endpoint except the lookup is `POST` with a JSON body
and answers `ResponseSuccessBO`.

| Endpoint | Body | Does |
|---|---|---|
| `GET /api/v1/partner-clients/{clientId}` | | Lookup for mclaim. Plain BO, 404 if unknown |
| `POST /api/v1/partner-clients/list` | | All partners |
| `POST /api/v1/partner-clients/get` | `{clientId}` | One partner |
| `POST /api/v1/partner-clients/create` | `{clientId, partnerCode, apiKey, active, permissions, callbackUrls}` | `active` defaults to true |
| `POST /api/v1/partner-clients/update` | `{clientId, ...}` | Only fields sent change. `permissions` and `callbackUrls` replace the whole set |
| `POST /api/v1/partner-clients/delete` | `{clientId}` | Deletes the partner and its rows. To stop a partner, prefer update with `active: false` |
| `POST /api/v1/permissions/list` | | All permission codes |
| `POST /api/v1/permissions/create` | `{code, description}` | |
| `POST /api/v1/permissions/update` | `{code, description}` | Only the description changes |
| `POST /api/v1/permissions/delete` | `{code}` | Refused while a partner still has it |

`apiKey` is input only: mdb encrypts it with `partner.api-key-secret` (the **same value as mclaim**) and stores
`api_key_enc`. Responses carry only `apiKeyEnc`.

Checks on create and update: permission codes must exist in `permission`; callback URLs must be absolute `http(s)` URLs.

Changes reach mclaim when its cache entry expires (`partner.cache.ttl`, 5 minutes by default).
