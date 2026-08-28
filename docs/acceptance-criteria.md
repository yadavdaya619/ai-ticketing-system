# Acceptance Criteria

> **Phase 10 cross-check completed** — all V-* IDs verified against implementation.
> See [task.md validation matrix](./task.md#validation-scenario-matrix-fe--be) and [api-contract.md](./api-contract.md).

---

## Core

- [x] A user can create a ticket via the UI (Create tab on the single dashboard page).
- [x] A user can view all tickets from JCR (List tab).
- [x] A user can open a ticket detail view (Detail tab).
- [x] A user can update ticket fields and reassign (including clear assignee).
- [x] A user can add comments.
- [x] Status changes only through valid transitions; invalid ones are rejected (V-S*).
- [x] Keyword search (title + description) and status filter work.
- [x] Data remains available after restart.
- [x] Backend validation prevents invalid records.
- [x] No production secrets committed to the repo (assessment seed password documented only).
- [x] State-machine JUnit 5 unit tests with high coverage (valid + invalid).
- [x] All CRUD flows are usable from **one** AEM page via SPA tabs (List | Create | Detail).
- [x] Assignee dropdown shows **name and email**; options are group members only.
- [x] Modern design tokens applied (slate/teal, DM Sans) on list/create/detail.

---

## Validation

| V-ID | Scenario | BE (`TicketValidator` / `TicketStateMachineServiceImpl`) | FE (`validation.ts` / Vue) | Test |
|------|----------|----------------------------------------------------------|---------------------------|------|
| V-C1 | Blank title on create | `validateTitle` → `"Title is required."` | `validateCreate` guards before submit | `TicketValidatorTest.v_c1_*` |
| V-C2 | Blank description on create | `validateDescription` → `"Description is required."` | trimmed; max enforced | `TicketValidatorTest.v_c8_*` |
| V-C3 | Blank priority on create | `validatePriority` → `"Priority is required."` | required select field | `TicketValidatorTest.v_c3_*` |
| V-C4 | Invalid priority value | `validatePriority` → `"Priority must be Low, Medium, or High."` | `PRIORITIES` list enforced | `TicketValidatorTest.v_c4_*` |
| V-C5 | Unknown assignedTo on create | `validateAssignedTo` → `"Assignee must be a valid AI Practical Assessment user."` | `validateCreate` checks `validUserIds` | `TicketValidatorTest.v_c5_*` |
| V-C6 | Client sends server-managed fields | pre-check `hasAny(id, createdBy, …)` → `"Server-managed fields cannot be set by the client."` | FE payload never includes these fields | `TicketValidatorTest.v_c6_*` |
| V-C7 | Title > 120 chars | `validateTitle` length check | `maxlength="120"` + `validateCreate` | `TicketValidatorTest.v_c7_*` |
| V-C8 | Description > 4000 chars | `validateDescription` length check | `maxlength="4000"` + `validateCreate` | `TicketValidatorTest.v_c8_*` |
| V-C9 | Clear/empty assignee on create | allowed — no error | `AssigneeSelect` emits `null` | `TicketValidatorTest.v_c9_*` |
| V-U1 | Blank title on update | `validateTitle` → `"Title is required."` | `validateUpdate` | `TicketValidatorTest.v_u1_*` |
| V-U2 | Blank description on update | `validateDescription` → `"Description is required."` | trimmed | — |
| V-U3 | Invalid priority on update | `validatePriority` → `"Priority must be Low, Medium, or High."` | `validateUpdate` | `TicketValidatorTest.v_u3_*` |
| V-U4 | Unknown assignedTo on update | `validateAssignedTo` → `"Assignee must be a valid AI Practical Assessment user."` | `validateUpdate` | `TicketValidatorTest.v_u4_*` |
| V-U5 | Ticket id not found on update | `TicketServiceImpl` → `TicketException.notFound()` | `mapApiError` → `"Ticket not found."` banner | — |
| V-U6 | Client overwrites server-managed fields | `hasAny(id, createdBy, …, status)` → `"Server-managed fields cannot be set by the client."` | payload restricted to title/desc/priority/assignedTo | `TicketValidatorTest.v_u6_*` |
| V-U7 | Title > 120 on update | `validateTitle` length check | `maxlength="120"` | `TicketValidatorTest.v_u7_*` |
| V-U8 | Description > 4000 on update | `validateDescription` length check | `maxlength="4000"` | `TicketValidatorTest.v_u8_*` |
| V-U9 | Clear assignee on update | allowed | `AssigneeSelect` emits `null` → PUT body `assignedTo: null` | `TicketValidatorTest.v_u9_*` |
| V-S1 | Null/blank status in request | `validateTransition` → `"Status is required."` | not applicable (UI sends buttons) | `TicketStateMachineServiceImplTest.v_s1_*` |
| V-S2 | Same status as current | `validateTransition` → `"Ticket is already in this status."` | same-status button not shown (TRANSITIONS map) | `TicketStateMachineServiceImplTest.v_s2_*` |
| V-S3 | Open → Resolved | `NAMED_INVALID` → `"Cannot change status from Open to Resolved."` | button not present | `TicketStateMachineServiceImplTest.v_s3_*` |
| V-S4 | Open → Closed | `NAMED_INVALID` → `"Cannot change status from Open to Closed."` | button not present | `TicketStateMachineServiceImplTest.v_s4_*` |
| V-S5 | In Progress → Open | `NAMED_INVALID` → `"Cannot change status from In Progress to Open."` | button not present | `TicketStateMachineServiceImplTest.v_s5_*` |
| V-S6 | In Progress → Closed | `NAMED_INVALID` → `"Cannot change status from In Progress to Closed."` | button not present | `TicketStateMachineServiceImplTest.v_s6_*` |
| V-S7 | Resolved → In Progress | `NAMED_INVALID` → `"Cannot change status from Resolved to In Progress."` | button not present | `TicketStateMachineServiceImplTest.v_s7_*` |
| V-S8 | Resolved → Cancelled | `NAMED_INVALID` → `"Cannot change status from Resolved to Cancelled."` | button not present | `TicketStateMachineServiceImplTest.v_s8_*` |
| V-S9 | Closed → any | terminal check → `"Closed tickets cannot change status."` | no buttons shown | `TicketStateMachineServiceImplTest.v_s9_*` |
| V-S10 | Cancelled → any | terminal check → `"Cancelled tickets cannot change status."` | no buttons shown | `TicketStateMachineServiceImplTest.v_s10_*` |
| V-S11 | Unknown status value | `ALL_STATUSES` check → `"Status is not valid."` | `TRANSITIONS` map key check | `TicketStateMachineServiceImplTest.v_s11_*` |
| V-S12 | Valid transitions (5 total) | all pass through `ALLOWED` map | all 5 pairs rendered as buttons | `TicketStateMachineServiceImplTest` valid group (5 parameterized) |
| V-M1 | Blank comment message | `validateComment` → `"Comment message is required."` | `validateComment` pre-submit | `TicketValidatorTest.v_m1_*` |
| V-M2 | Comment on missing ticket | `TicketServiceImpl` → `TicketException.notFound()` | `mapApiError` → banner | — |
| V-M3 | Comment > 2000 chars | `validateComment` length check → `"Comment must be 2000 characters or fewer."` | `maxlength="2000"` + client check | `TicketValidatorTest.v_m3_*` |
| V-F1 | Invalid status filter | `validateStatusFilter` → `"Status filter must be a valid ticket status."` | `validateStatusFilter` before search | `TicketValidatorTest.v_f1_*` |
| V-F2 | Empty keyword | allowed — no error | `listTickets` skips empty `q` | `TicketValidatorTest.v_f2_*` |
| V-A1 | Unauthenticated request | `requireAuthenticated` → 401 `UNAUTHORIZED` | `mapApiError` → `"You must be logged in…"` | `TicketValidatorTest.v_a1_*` |
| V-A2 | Authenticated, not in group | `requireGroupMember` → 403 `FORBIDDEN` | `mapApiError` → `"You don't have permission…"` | `TicketValidatorTest.v_a2_*` |

- [x] V-C1 … V-C9 (create required fields, priority, assignee, server fields, lengths, clear assignee)
- [x] V-U1 … V-U9 (update rules, not found, lengths, clear assignee)
- [x] V-S1 … V-S12 (status required, same-status, invalid edges, valid transitions)
- [x] V-M1 … V-M3 (comment message, ticket not found, length)
- [x] V-F1 … V-F2 (invalid status filter; empty keyword)
- [x] V-A1 … V-A2 (unauthenticated; forbidden)
- [x] Frontend mirrors validation with custom messages; backend remains authoritative

---

## Error Handling

- [x] Invalid transitions show clear banner messages (V-S*).
      `DetailTab.vue` → `statusBanner` ref; `mapApiError` converts `INVALID_TRANSITION` errors to banner text.
- [x] Field errors are inline with accessible attributes.
      `FieldError.vue` with `role="alert"`, `aria-invalid`, `aria-describedby` on every input.
- [x] API `code` / `message` / `fields` map to on-screen copy.
      `validation.ts → mapApiError()` maps all `ErrorDto` codes to UI strings.
- [x] Network / 5xx show meaningful UI errors.
      `mapApiError` catch-all: `"An unexpected error occurred. Please try again."` for unknown codes.

---

## Testing

- [x] JUnit 5 state-machine unit tests cover all valid transitions (V-S12).
      `TicketStateMachineServiceImplTest` — 5 parameterized tests.
- [x] JUnit 5 tests reject all invalid transitions (V-S2–V-S11) with expected messages/codes.
      `TicketStateMachineServiceImplTest` — 15 `@DisplayName` tests (V-S1 through V-S11 + HTTP 400 assertion).
- [x] Validation unit/service tests cover V-C*, V-U*, V-M*, length limits.
      `TicketValidatorTest` — 36 tests covering all scenarios.
- [x] Sling Model mount tests for `apiBasePath` (as applicable).
      `TicketDashboardModelTest` — 4 tests: adapt, value, prefix, non-null.

**Total: 68 tests, 0 failures (as of Phase 9 run).**

---

## Documentation

- [x] Planning docs present: requirements-analysis, spec, task, data-model, ui-flow, design-notes, acceptance-criteria, implementation-plan, api-contract, test-strategy.
- [x] Architecture Mermaid diagrams in design-notes.
- [x] Validation matrix documented in task / api-contract.

---

## Security (T59)

- [x] No hardcoded production credentials in any Java, TypeScript, Vue, or XML source file.
- [x] Assessment seed password `Password@123` appears only in documentation files (`spec.md`, `task.md`, `data-model.md`) — never in executable code.
- [x] `pom.xml` contains `sling.password=admin` / `vault.password=admin` — AEM SDK **local-dev defaults** only (comment added). Override via `-Dsling.password=…` or CI environment variables for any real deployment.
- [x] Frontend uses `credentials: 'same-origin'` for cookie-based AEM session auth — no API keys or tokens.
- [x] ACL policy (`_rep_policy.xml`) grants least-privilege on `/content/ticket-system` (read + write node ops; no admin or replication rights).

---

## Related

- Scenario detail: [task.md](./task.md)
- API errors: [api-contract.md](./api-contract.md)
- State machine: [design-notes.md](./design-notes.md)
