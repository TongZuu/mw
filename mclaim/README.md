# mclaim

Microservice that receives API calls from partners (PA, PB, and more later).
It was called **MA** in earlier notes.

Requests arrive through the facade sidecar in the same pod, which validates the Auth0 JWT.
mclaim does not connect to Auth0 and does not access the database directly: partner data comes from `mdb`.

## Planned for multi-partner support

- `PartnerAuthFilter` and `PartnerAuthenticationToken`: identify the partner by `client_id`.
- `SecurityConfig` with `@PreAuthorize` permission codes.
- A cached partner lookup that calls mdb.
- Per-partner services chosen through a registry (Strategy pattern).
- A Feign callback client with a per-partner URL and api_key.

Details are in `../partner-auth-handoff.md`. The project structure will follow the real mclaim layout once it is confirmed.
