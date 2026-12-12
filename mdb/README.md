# mdb

Microservice that owns **all database access**. Other services (such as `mclaim`) do not connect to the database directly; they call mdb.

## Planned for multi-partner support

- Tables `partner_client`, `partner_callback` and `partner_permission` (see `../partner-auth-handoff.md`).
- Entities and repositories for those tables.
- An internal API that `mclaim` calls to look up a partner by `client_id`.

The project structure will follow the real mdb layout once it is confirmed.
