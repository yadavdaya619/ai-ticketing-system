# Test Strategy

## Test Scope

- **In scope:** Status state machine; ticket/comment validation (V-*); field length limits; keyword search (title + description); thin Sling Model mount props; core API auth/forbidden behaviors as feasible; frontend error display for key forms.
- **Stack:** **JUnit 5** (Jupiter) in `core` module; AemContext where OSGi/request adaptation helps; frontend component tests as the project toolchain allows.

## Unit Tests

### State machine (mandatory — high coverage)

| Coverage | Scenarios |
|----------|-----------|
| Valid succeed | V-S12: Open→In Progress, Open→Cancelled, In Progress→Resolved, In Progress→Cancelled, Resolved→Closed |
| Invalid rejected | V-S2 (same status), V-S3–V-S11 (illegal edges, Closed/Cancelled terminal, unknown status) |
| Missing status | V-S1 |

Assert expected error `code` / `message` on rejection. Prefer testing the state-machine service directly with JUnit 5 assertions.

### Validation / services

- Create: V-C1–V-C8 (and V-C9 allowed empty assignee)
- Update: V-U1–V-U8 (V-U9 clear assignee allowed)
- Comments: V-M1, V-M3
- Search filter: V-F1 invalid status

### Sling Model

- Mount model exposes `apiBasePath` (and any default tab) from configuration/request as designed

## Component Tests

- Create/Edit forms: inline messages for required/length/priority
- Status controls: only valid next states enabled; banner on V-S* API error
- Assignee dropdown: label shows name and email
- Tab shell: List → Create / Detail navigation; Detail empty state without selection

## API / Integration Tests

- CRUD + comments against AemContext / mocked JCR as feasible
- Search matches title and description
- V-A1 / V-A2 when test harness can simulate anonymous / non-group user
- Persistence smoke after package install (manual or IT if available)

## Edge Case Tests

- Clear assignee on create/update
- Client-supplied server-managed fields rejected (V-C6, V-U6)
- Empty keyword (V-F2) returns unfiltered-by-keyword list
- Comment on missing ticket (V-M2)

## Tests Not Covered (and why)

| Area | Why |
|------|-----|
| Full browser E2E across all V-* | Assessment emphasizes unit state-machine + targeted FE; E2E optional later |
| Concurrent edit / optimistic locking | Out of product scope |
| Email notifications | Out of scope |
| Load / performance testing | Not required by Core AC |

## Related

- [acceptance-criteria.md](./acceptance-criteria.md)
- [task.md](./task.md) Phase 9
- [api-contract.md](./api-contract.md)
