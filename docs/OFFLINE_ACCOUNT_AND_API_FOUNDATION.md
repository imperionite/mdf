# MDF offline account and API foundation

## Current scope

- Room remains the local source of truth. Core prescription and purchase flows do not require a network connection.
- Database version 7 adds `ownerAccountId` to prescriptions and pending outbox operations. Existing records and queued operations migrate to the `local` partition.
- `isDemoData` marks bundled evaluation prescriptions. Demo records remain visible in the local partition but must never be included in API payloads.
- Child rows inherit ownership through their parent prescription/purchase relationships; ownership is not duplicated on every child row.
- Repository writes continue to enqueue outbox operations inside the same Room transaction.
- Outbox reads for future workers can be scoped by account using `getPendingOperationsForAccount`.
- `AccountSessionManager` currently stores a local account partition selection only. It is not authentication. A future Ktor login response must supply the stable server account UUID.
- Retrofit/OkHttp and an HTTPS placeholder base URL are configured. No API endpoints, tokens, or background sync are implemented yet.

## Account partition rules

1. The default account is `local`; all existing records migrate to it.
2. Do not silently claim local records for a newly authenticated account. An explicit import/claim flow must be designed later.
3. A repository instance is constructed with one account ID. Recreate repositories when the active account changes.
4. Never upload records where `isDemoData = true`; repository mutations of demo aggregates do not enqueue outbox operations.
5. Sign-out should return to the local partition until a proper authentication flow is implemented.

## Future API contract requirements

- Use `syncId` and `operationId` as stable client-generated UUIDs.
- Treat each prescription and purchase batch as an aggregate payload. Purchase batch items are replaced as part of a batch upsert.
- The server must enforce ownership from the verified access token, not trust a client-supplied owner ID.
- The server must make `operationId` idempotent and return an acknowledgement before the client removes an outbox row.
- The client must retain outbox entries on network errors or non-success responses.
- Add server version/revision fields and conflict policy when the API contract is designed; do not silently last-write-wins.

## Configuration

`MDF_API_BASE_URL` defaults to `https://mdf-api.example.invalid/`. Override it for a development build with `-PMDF_API_BASE_URL=https://your-host/`. The value must end with `/` for Retrofit. Replace it when a real HTTPS Ktor endpoint exists. PostgreSQL credentials belong only in the Ktor server environment, never in the Android app.
