# mdb

Microservice that owns **all database access**. Other services (such as `mclaim`) do not connect to the database directly; they call mdb.

Design and package meanings: `../partner-auth-handoff.md`.

## Where each file goes

- `NEW`: add the file.
- `STAND-IN`: already exists in the real project. The copy here is only so this code compiles; do not copy it.

```
mdb/
├── pom.xml                                     STAND-IN
├── .database/
│   └── partner_client.sql                      NEW   DDL for partner_client, partner_callback, partner_permission
└── src/
    ├── main/java/com/example/
    │   ├── base/                                  STAND-IN  BaseDO and AbstractBO from the shared base library
    │   ├── mdb/
    │   │   ├── controller/
    │   │   │   └── PartnerClientController.java   NEW   GET /api/v1/partner-clients/{clientId}
    │   │   ├── domain/
    │   │   │   └── PartnerClientBO.java           NEW   extends AbstractBO<PartnerClientDO>
    │   │   ├── facade/
    │   │   │   └── PartnerClientFacade.java       NEW
    │   │   ├── repositories/
    │   │   │   ├── PartnerClientRepository.java   NEW   extends JpaRepository<PartnerClientDO, String>
    │   │   │   └── models/
    │   │   │       └── PartnerClientDO.java       NEW   @Entity, extends BaseDO; permissions and callbacks
    │   │   │                                            as @ElementCollection
    │   │   └── service/
    │   │       └── PartnerClientService.java      NEW
    │   └── Microservice.java                      STAND-IN
    └── test/java/com/example/mdb/
        ├── controller/PartnerClientControllerTest.java     200 and 404
        └── repositories/PartnerClientRepositoryTest.java   entity matches the DDL
```

One entity covers all three tables: `partner_permission` maps to a `Set<String>` and
`partner_callback` maps to a `Map<String, String>` (business_type → callback_url), both with `@ElementCollection`.

The endpoint returns the api_key still encrypted; mclaim decrypts it. Keep the endpoint reachable inside the cluster only.
