# mdb

Microservice that owns **all database access**. Other services (such as `mclaim`) do not connect to the database directly; they call mdb.

Design and package meanings: `../partner-auth-handoff.md`.

## Where each class goes

`NEW` is a file to add. Folders without a mark are existing ones left as they are.

```
mdb/
├── .database/
│   └── partner_client.sql                     NEW   DDL for partner_client, partner_callback, partner_permission
├── .kubernetes/
└── src/
    ├── main/
    │   ├── java/com/example/
    │   │   ├── mdb/
    │   │   │   ├── aop/
    │   │   │   ├── configuration/
    │   │   │   ├── controller/
    │   │   │   │   └── PartnerClientController.java   NEW   returns a partner by client_id, for mclaim
    │   │   │   ├── domain/
    │   │   │   │   └── PartnerClientResBO.java        NEW   API response
    │   │   │   ├── error/
    │   │   │   ├── facade/
    │   │   │   │   └── PartnerClientFacade.java       NEW
    │   │   │   ├── repositories/
    │   │   │   │   ├── PartnerClientRepository.java   NEW   extends JpaRepository<PartnerClient, String>
    │   │   │   │   └── models/
    │   │   │   │       └── PartnerClient.java         NEW   @Entity; callbacks and permissions
    │   │   │   │                                            as @ElementCollection
    │   │   │   ├── serializer/
    │   │   │   ├── service/
    │   │   │   │   └── PartnerClientService.java      NEW
    │   │   │   └── util/
    │   │   ├── claimreserve/
    │   │   ├── configuration/
    │   │   ├── serializer/
    │   │   ├── GlobalControllerExceptionHandler.java
    │   │   └── Microservice.java
    │   └── resources/
    │       └── config/
    └── test/
```

One entity covers all three tables: `partner_permission` maps to a `Set<String>` and
`partner_callback` maps to a `Map<String, String>` (business_type → callback_url), both with `@ElementCollection`.
