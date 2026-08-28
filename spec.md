# Support Ticket Management Specification

## Scope

This specification defines the first production-shaped increment of the Support Ticket Management System. It covers the AEM page shell, Vue 3 dashboard, JSON APIs, JCR persistence, AEM-user lookup, backend validation, concurrency handling, and state-machine tests.

Out of scope: user-management UI, ticket deletion (hard or soft), comment editing/deletion, notifications, file attachments, SLA automation, reporting, audit event logs, and localization.

## Locked Decisions

Decided 2026-08-24. Source: product clarifications resolved for AEM Cloud Service performance.

| Topic | Decision |
|---|---|
| Assignee list | Group `ticket-agents` only, max 100 members, sorted by name. No `/home/users` tree walk. |
| Authorization | Any authenticated AEM user may operate on any ticket. |
| Deletion | Not supported. |
| Comments | Plain text, 1–2000, immutable. Allowed unless status is `CANCELLED`. |
| Field lengths | Title 1–150; description 1–4000. |
| Search | Case-insensitive **title** via persisted `titleLower`. Description is display-only on list cards, not queried. |
| Pagination | Default 20, maximum 50, `updatedAt` descending. |
| Terminal tickets | Closed and Cancelled reject field updates and further status changes. Closed still accepts comments. |
| Routing | Vue hash mode on `/content/ai-ticketing-system/us/en/tickets`. |
| Locale | English only. |

## Architecture

```mermaid
flowchart LR
    Browser[Vue 3 hash app + Tailwind] -->|JSON + CSRF| Dispatcher
    Dispatcher --> AEM[AEM resource-type servlets]
    AEM --> Service[Ticket services and validators]
    Service --> Tickets[(JCR ticket data)]
    Service --> Group[ticket-agents group members]
    Page[AEM ticket dashboard page] --> Browser
```

### Module Responsibilities

- `core`: DTOs, enums, state machine, validators, repository/service interfaces and implementations, and resource-type servlets.
- `ui.apps`: ticket-dashboard component, Oak index, HTL mount element, and generated client library.
- `ui.content`: dashboard page, API resource nodes, and initial ticket data root.
- `ui.config`: service-user mappings and environment-specific OSGi configuration.
- `ui.frontend`: Vue 3 application, hash router, API client, stores/composables, components, and Tailwind source.
- `dispatcher`: allow the required API URLs and methods; do not cache personalized APIs.
- `all`: include deployable packages and the core bundle.

## Repository Paths

- Dashboard page: `/content/ai-ticketing-system/us/en/tickets`
- API resources: `/content/ai-ticketing-system/api`
- Ticket data: `/content/ai-ticketing-system/data/tickets`
- Component: `/apps/ai-ticketing-system/components/ticket-dashboard`
- Client library: `/apps/ai-ticketing-system/clientlibs/clientlib-ticketing`
- Oak index: `ui.apps/src/main/content/jcr_root/oak:index/` (immutable package; never created at runtime)

Runtime code may write only to the ticket data path.

## Backend Design

### Domain Types

- `TicketStatus`: `OPEN`, `IN_PROGRESS`, `RESOLVED`, `CLOSED`, `CANCELLED`
- `TicketPriority`: `LOW`, `MEDIUM`, `HIGH`, `CRITICAL`
- `Ticket`: required fields plus `revision` and server-maintained `titleLower`
- `Comment`: required fields from the requirements
- Request and response DTOs must not expose JCR APIs or mutable repository objects.

### State Machine

| Current status | Allowed next statuses | Field updates | Comments |
|---|---|---|---|
| Open | In Progress, Cancelled | Yes | Yes |
| In Progress | Resolved, Cancelled | Yes | Yes |
| Resolved | Closed | Yes | Yes |
| Closed | None | No | Yes |
| Cancelled | None | No | No |

The transition service is the single backend authority. Direct status mutation in a generic update operation is rejected. Update of title, description, priority, or assignee on Closed or Cancelled returns `400 TICKET_READ_ONLY`.

### Persistence

Tickets are stored as child resources of `/content/ai-ticketing-system/data/tickets`. Each ticket owns a `comments` child. UUID names avoid collisions.

On create and on title change, persist `titleLower` as the trimmed, Unicode-lowercased title for indexed search.

All writes use a service resource resolver in a try-with-resources block. A write validates the caller, input, expected revision, current state, and referenced assignee before committing.

### Concurrency

Every ticket has a `revision` property beginning at `1`. Update, status, and comment requests send the last observed revision. If it differs from the repository value, the API returns `409 TICKET_VERSION_CONFLICT` and does not commit. Successful mutations increment the revision and update `updatedAt`.

### Search and Pagination

- Default page size: 20
- Maximum page size: 50 (reject larger with `400`)
- Keyword: optional; if present, trimmed, max 200 characters; match `titleLower` containing the lowercased term (escape `%` and `_` for `LIKE`)
- Status: optional exact enum match
- Sort: `updatedAt` descending
- Return `items`, `page`, `pageSize`, and `hasMore`
- Query limit: `pageSize + 1` only
- Oak index in `ui.apps` on ticket nodetype/path with properties `status`, `titleLower`, `updatedAt`

Do not use `jcr:contains` on `description` for list search.

### Assignee Lookup

Resolve members of `/home/groups/.../ticket-agents` (or UserManager `getAuthorizable("ticket-agents")`). Skip disabled users and system users. Cap at 100. Sort by display name. Validate `assignedTo` against this same set on create/update.

## API Shape

Resource-type servlets use selectors on packaged API resources. Request/response examples will be recorded in `api-contract.md` during implementation.

| Operation | Method | Example URL |
|---|---|---|
| List/search tickets | GET | `/content/ai-ticketing-system/api/tickets.list.json` |
| Create ticket | POST | `/content/ai-ticketing-system/api/tickets.create.json` |
| Read ticket | GET | `/content/ai-ticketing-system/api/tickets.item.json/{ticketId}` |
| Update ticket | PUT | `/content/ai-ticketing-system/api/tickets.item.json/{ticketId}` |
| Transition status | POST | `/content/ai-ticketing-system/api/tickets.status.json/{ticketId}` |
| List comments | GET | `/content/ai-ticketing-system/api/tickets.comments.json/{ticketId}` |
| Add comment | POST | `/content/ai-ticketing-system/api/tickets.comments.json/{ticketId}` |
| List eligible users | GET | `/content/ai-ticketing-system/api/users.list.json` |

List query params: `q` (title keyword), `status`, `page` (1-based), `pageSize`.

Mutation requests require `Content-Type: application/json` and a valid CSRF token. GET APIs send `Cache-Control: private, no-store`.

### Error Contract

```json
{
  "status": 400,
  "code": "VALIDATION_FAILED",
  "message": "One or more fields are invalid.",
  "fieldErrors": {
    "title": "Title is required."
  }
}
```

Expected statuses include `400`, `401`, `403`, `404`, `409`, `415`, and `500`.

Stable codes include `VALIDATION_FAILED`, `INVALID_TRANSITION`, `TICKET_READ_ONLY`, `COMMENT_NOT_ALLOWED`, `TICKET_VERSION_CONFLICT`, `TICKET_NOT_FOUND`, `INVALID_ASSIGNEE`.

## Frontend Design

- Vue 3 with TypeScript and Vue Router in **hash** mode.
- Tailwind CSS compiled into the AEM client library; no runtime CDN.
- Routes:
  - `#/tickets`: dashboard/list
  - `#/tickets/new`: create form
  - `#/tickets/:ticketId`: detail, edit, transition, and comments
- The HTL component renders only the mount element and safe configuration data.
- The API client owns CSRF retrieval, JSON parsing, timeout handling, and normalized errors.
- Assignee options are loaded once per session from the users API.
- Forms show field-level backend errors.
- On `409`, the UI explains that the ticket changed and offers a reload.
- Closed tickets: hide field editors; show comment form.
- Cancelled tickets: hide field editors, status actions, and comment form.

## Security

- Require authenticated AEM users.
- Use a dedicated service user with read/write access only to `/content/ai-ticketing-system/data/tickets`.
- Validate that assignee IDs are members of `ticket-agents`.
- Never accept `createdBy`, `createdAt`, `updatedAt`, `titleLower`, or `revision` as client-controlled persisted values.
- Escape all user-provided text; comments are plain text.
- Allow only the required API patterns and HTTP methods through Dispatcher.
- Do not cache personalized or mutation API responses.

## Validation Baseline

- Title: required, trimmed, 1–150 characters.
- Description: required, trimmed, 1–4000 characters.
- Priority: required enum.
- Assignee: optional; when present, must be an enabled `ticket-agents` member.
- Comment: required, trimmed, 1–2000 characters; rejected if ticket status is `CANCELLED`.
- Search term: trimmed, maximum 200 characters.
- Ticket ID: UUID format.
- `pageSize`: 1–50.

## Testing

- Unit tests for every valid and invalid state transition.
- Unit tests that field updates fail on Closed and Cancelled, and comments fail on Cancelled.
- Unit tests for validation, revision conflict handling, and service behavior.
- Servlet tests for status codes and error payloads.
- Repository tests with AEM Mocks for ticket/comment mapping and `titleLower`.
- Frontend component tests for forms, hash routes, and error states.
- API integration tests for the primary CRUD flow.
- Cypress smoke test for create, list, detail, update, transition, and comment.

## Definition of Done

- Mandatory acceptance criteria pass.
- `mvn clean install` succeeds.
- Frontend lint, type checks, and tests succeed.
- No unbounded query or runtime write to immutable paths exists.
- List queries use the packaged Oak index; assignee lookup uses group membership.
- Dispatcher rules expose only the intended API surface.
- Architecture, API, test, and operational documentation reflect the implementation.
