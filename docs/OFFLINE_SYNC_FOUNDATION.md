# MDF offline synchronization foundation (Room v6)

## Scope of this change

This change prepares the current Room database and repository mutations for a future cloud synchronization worker. It does not yet add authentication, an HTTP client, a REST API, or a cloud database.

## Database changes

- Room database version advances from 5 to 6.
- The four synchronized data entities (`prescriptions`, `prescription_medicines`, `purchase_batches`, and `purchase_batch_items`) gain a stable UUID `syncId` with a unique index.
- Existing rows receive generated UUID values in migration `MIGRATION_5_6`; existing numeric primary keys and foreign-key relationships are retained.
- A `pending_sync_operations` table provides a durable transactional outbox. Its auto-incrementing local `id` preserves enqueue order; `operationId` is a unique UUID for future API idempotency.
- Outbox operations are currently aggregate-level `UPSERT` or `DELETE` entries for prescriptions and purchase batches.

## Repository behavior

Prescription create/update/delete operations and purchase-batch create/update/delete operations enqueue their aggregate operation in the same Room transaction as the local mutation. If the local transaction fails, its outbox insert rolls back with it.

Prescription medicine UUIDs are retained when an existing medicine row is edited. Purchase-batch items are recreated by the existing update behavior; the future purchase-batch API contract should therefore treat the batch as an aggregate snapshot rather than assuming child item IDs remain stable across an edit.

Demo seed data is intentionally not placed in the outbox. It remains local demonstration data unless a later explicit product decision says otherwise.

## Individual-account ownership: required next step

The current MDF application does not yet implement user accounts or an authenticated session. This change deliberately does not invent a local account identifier or silently assign existing records to an account.

Before enabling remote synchronization, add local account ownership and account-scoped DAO/repository access. The authenticated account identifier must be associated with each prescription aggregate (and available to outbox processing). Child medicines and purchase batches inherit ownership through their prescription relationship. The Ktor API must derive the cloud owner from the authenticated token, never trust an owner ID supplied in a request body, and enforce ownership on every read/write/delete.

Existing local records need an explicit first-login claim/import policy. Do not upload them automatically to whichever account happens to log in first without a clear user confirmation and migration rule. Switching accounts must not expose another account's cached records.

## Follow-up work

1. Add account/session model and local account ownership.
2. Scope every local query and mutation to the active account.
3. Define API DTOs for prescription and purchase-batch aggregate snapshots.
4. Implement Ktor authentication, ownership enforcement, and PostgreSQL transactions.
5. Implement a sync worker that reads outbox entries in `id` order, retries transient failures, and removes entries only after server acknowledgement.
6. Implement pull synchronization, version checks, conflict handling, and deletion tombstones.

## Verification status

The migration SQL was exercised against a representative SQLite v5 schema: existing rows were retained, generated identifiers parsed as UUIDs, and the outbox/index structures were created. A Gradle build and Android instrumentation tests have not been run in this environment because the Gradle wrapper distribution could not be downloaded (`services.gradle.org` DNS/network access unavailable). Run `./gradlew :app:assembleDebug` and `./gradlew :app:connectedDebugAndroidTest` in Android Studio or an environment with the configured Gradle distribution and Android SDK before merging.
