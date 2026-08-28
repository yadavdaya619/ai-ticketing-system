# PR Description

## Summary

This PR delivers the **Support Ticket Management System** for the AI Practical Assessment AEM as a Cloud Service project. Internal employees can create, list, view, update, comment on, search, and progress support tickets through an enforced status lifecycle. All UI lives on a single AEM dashboard page (`/content/ai-practical-assessment/us/en/ticket-system`) as a Vue 3 SPA with three tabs (List, New Ticket, Ticket Detail). Ticket and comment data persist in JCR under `/content/ticket-system` on the AEM Author instance. Domain logic runs in OSGi services exposed via Sling JSON servlets at `/bin/ai-practical-assessment/tickets`.

The project follows the standard AEM Cloud Service multi-module layout (Author `localhost:6502`, Publish `localhost:6503`, Dispatcher module in the Maven reactor) with least-privilege ACLs for group `ai-practical-assessment`.

## Features Implemented

### Ticket management (CRUD — no delete)

- **Create** tickets with title, description, priority (`Low` / `Medium` / `High`), and optional assignee
- **List** all tickets with optional keyword search and status filter
- **Get** ticket detail by ID
- **Update** ticket fields (title, description, priority, assignee — including clearing assignee)
- Server-managed fields: `id` (UUID), `createdBy`, `createdAt`, `updatedAt`
- **Not implemented:** ticket delete (no DELETE servlet method or service method)

### Comments

- **List** comments on a ticket (`GET .../tickets.json/{ticketId}/comments`)
- **Add** comment with message body (`POST .../tickets.json/{ticketId}/comments`)
- Server sets `id`, `ticketId`, `createdBy`, `createdAt`
- **Not implemented:** comment update or delete

### Status state machine

Enforced on a dedicated status-change endpoint (`POST .../tickets.json/{ticketId}/status`):

| From | Allowed transitions |
|------|---------------------|
| Open | In Progress, Cancelled |
| In Progress | Resolved, Cancelled |
| Resolved | Closed |
| Closed | *(terminal — no further changes)* |
| Cancelled | *(terminal — no further changes)* |

Invalid transitions return HTTP 400 with code `INVALID_TRANSITION` and scenario-specific messages (V-S1–V-S11).

### Search and filter

- **Keyword search** (`q` query param): case-insensitive `contains` on **title** and **description** only
- **Status filter** (`status` query param): exact match on ticket status; invalid values rejected (V-F1)
- Empty keyword applies no text filter (V-F2); status filter may still apply
- **Not filterable:** priority, assignee, createdBy, dates, or comment text
- **Not implemented:** pagination (`offset` / `limit`); list returns all matching tickets in memory

### Assignee dropdown

- `GET /bin/ai-practical-assessment/tickets/users.json` returns members of group `ai-practical-assessment` with `id`, `name`, `email`, `role`
- Frontend displays **name (email)** in the assignee selector

### Authentication and authorization (mandatory — not a custom auth system)

- AEM session cookie authentication (`credentials: 'same-origin'` on all API calls)
- Unauthenticated requests → 401 `UNAUTHORIZED` (V-A1)
- Authenticated users not in `ai-practical-assessment` → 403 `FORBIDDEN` (V-A2)
- CSRF token (`CSRF-Token` header) on POST/PUT mutating requests via Granite `/libs/granite/csrf/token.json`
- **Not implemented:** custom login UI, JWT/OAuth, API keys, or Swagger/OpenAPI documentation

### Frontend dashboard (Vue 3 SPA)

- Single AEM page with tab navigation (no Vue Router): List | Create | Detail
- Optional URL query-param sync (`tab`, `ticketId`)
- Client-side validation mirroring backend V-C*, V-U*, V-S*, V-M*, V-F*, V-A* scenarios
- Tailwind CSS v4 design tokens and DM Sans typography
- Shared inline field errors and form-level error banners

## Technical Changes

### `core` — OSGi bundle

| Area | Files / components |
|------|-------------------|
| Services | `TicketServiceImpl`, `TicketStateMachineServiceImpl`, `TicketUserServiceImpl` |
| Servlets | `TicketServlet` (`/bin/ai-practical-assessment/tickets`), `TicketUsersServlet`, `AbstractTicketServlet` |
| Validation | `TicketValidator` (V-C*, V-U*, V-M*, V-F*, V-A*) |
| DTOs | `TicketDto`, `CommentDto`, `UserDto`, `ErrorDto` |
| Constants | `TicketConstants` (paths, property names, allowed values, length limits) |
| Sling Model | `TicketDashboardModel` — thin mount config exposing `apiBase` only |
| Exceptions | `TicketException` with stable `{ code, message, fields }` error contract |

REST endpoints (all `.json` extension):

| Method | Path | Purpose |
|--------|------|---------|
| GET | `/content/ai-ticketing-system/api/tickets.list.json` | List / search / filter |
| POST | `/content/ai-ticketing-system/api/tickets.list.json` | Create ticket |
| GET | `/content/ai-ticketing-system/api/tickets.list.json/{ticketId}` | Get ticket |
| PUT | `/content/ai-ticketing-system/api/tickets.list.json/{ticketId}` | Update ticket |
| POST | `/content/ai-ticketing-system/api/tickets.list.json/{ticketId}/status` | Change status |
| GET | `/content/ai-ticketing-system/api/tickets.list.json/{ticketId}/comments` | List comments |
| POST | `/content/ai-ticketing-system/api/tickets.list.json/{ticketId}/comments` | Add comment |
| GET | `/content/ai-ticketing-system/api/users.list.json` | List assignees |

### `ui.apps` — HTL component

- `ticket-dashboard` component: HTL template mounts `#ticket-app` with `data-cmp-is="ticketDashboard"` and `data-api-base` from Sling Model
- `clientlib-site` receives Webpack-built Vue bundle and Tailwind CSS

### `ui.frontend` — Vue 3 + TypeScript

- `App.vue` — tab shell and query-param state
- `ListTab.vue` — search, status filter, ticket table
- `CreateTab.vue` — create form with validation
- `DetailTab.vue` — view/edit ticket, status actions, comments
- `api.ts` — typed REST client with CSRF handling
- `validation.ts` — client-side validation and status transition map

### `ui.content` — JCR seed content

- Dashboard page at `/content/ai-practical-assessment/us/en/ticket-system` with `ticket-dashboard` component instance
- Ticket root folder at `/content/ticket-system` (`sling:OrderedFolder`)
- ACL policies: group `ai-practical-assessment` has ticket CRUD on `/content/ticket-system` and read on the dashboard page

### `dispatcher` — Cloud Dispatcher module

- Standard AEM Cloud Service archetype configuration included in the Maven reactor
- `CONTENT_FOLDER_NAME` set to `ai-practical-assessment` for site content
- **No ticket-specific** dispatcher farms, filters, cache rules, or vhost entries (ticket APIs and data are Author-scoped)

### `ui.config`

- Archetype OSGi runmode configs (repoinit, CORS, logging); no ticket-system-specific OSGi configuration

## Database Changes

This is an AEM project — there is no relational database or schema migration. Persistence is JCR content stored on the **Author** instance.

### Content model

```
/content/ticket-system/                    sling:OrderedFolder (seeded in ui.content)
  {ticketId}/                              nt:unstructured (created at runtime)
    id                                     UUID (matches node name)
    title                                  string (max 120)
    description                            string (max 4000)
    priority                               Low | Medium | High
    status                                 Open | In Progress | Resolved | Closed | Cancelled
    assignedTo                             AEM user id (optional)
    createdBy                              AEM user id (server-set)
    createdAt                              ISO-8601 string (server-set)
    updatedAt                              ISO-8601 string (server-set)
    comments/                              nt:unstructured (created on first comment)
      {commentId}/                         nt:unstructured
        id                                 UUID
        ticketId                           parent ticket id
        message                            string (max 2000)
        createdBy                          AEM user id
        createdAt                          ISO-8601 string
```

### Package and ACL changes (`ui.content`)

| Path | Change |
|------|--------|
| `/content/ticket-system` | New `sling:OrderedFolder` root with merge install |
| `/content/ticket-system/_rep_policy.xml` | ACL: `ai-practical-assessment` group — read, addChildNodes, modifyProperties, removeChildNodes, removeNode |
| `/content/ai-practical-assessment/us/en/ticket-system` | New dashboard `cq:Page` with `ticket-dashboard` component |
| `/content/.../ticket-system/_rep_policy.xml` | ACL: `ai-practical-assessment` group — read only |

Ticket and comment nodes are created at runtime by `TicketServiceImpl` via the authenticated user's JCR session; they are **not** seeded as sample data. User accounts and group membership are provisioned externally on the AEM Author (documented in `spec.md`), not shipped in content packages.

No replication workflow or Publish-side ticket storage is implemented — ticket data remains on Author.

## Testing Done

### Unit tests (JUnit 5) — `core/src/test/java/.../ticketsystem/`

| Test class | Coverage |
|------------|----------|
| `TicketStateMachineServiceImplTest` | All 5 valid transitions (V-S12); all invalid transitions V-S2–V-S11 with expected codes/messages |
| `TicketValidatorTest` | V-C*, V-U*, V-M*, V-F*, V-A* field and filter validation |
| `TicketServiceImplTest` | List tickets, case-insensitive keyword search on title/description, status filter |

Run: `mvn clean test` from project root.

### Not completed / out of scope

| Item | Status |
|------|--------|
| Frontend Vitest tests (tab navigation, inline error messages) | Not implemented — requires Vitest setup (`task.md` T56, T58) |
| `TicketDashboardModelTest` | Not present in repo |
| Servlet integration tests | No `*Servlet*Test` classes |
| `it.tests` ticket-specific HTTP tests | None found |
| Phase 8 manual verification (full Maven build, deploy smoke-test, JCR restart persistence) | Unchecked in `task.md` (T49–T51) |

### Manual / runtime validation performed

- CSRF token integration for mutating API calls (documented in `debugging-notes.md`, `review-fixes.md`)
- Dashboard rendering after component placement in editable-template hierarchy
- List/search bug fix: removed incorrect primary-node-type gate in `TicketServiceImpl` with regression tests added

## AI Usage Summary

**Primary tool:** Cursor (chat/Composer, Agent, Plan, Ask, and Debug modes) with project rules under `.cursor/rules/` and AEM skills routing via `.agents/skills/`.

**Workflow:**

1. **Requirements** — Brief (`AEM-Ticket-System.md`) expanded into `requirements-analysis.md`, `spec.md`, `acceptance-criteria.md`, and ordered `task.md` checklist
2. **Design** — Architecture (`design-notes.md`), JCR model (`data-model.md`), REST contract (`api-contract.md`), UI flow (`ui-flow.md`), test strategy (`test-strategy.md`)
3. **Implementation** — Phase-by-phase execution from `task.md` (Tailwind setup → JCR foundation → OSGi services → servlets → HTL/Vue SPA → validation matrix)
4. **Debugging** — Runtime issues corrected with AI assistance (CSRF 403, Sling Model package export, list/search primary-type gate, AEM port 6502 vs 4502)
5. **Review** — Code review and debugging notes captured in `code-review-notes.md`, `debugging-notes.md`, `review-fixes.md`

**Prompt history** is recorded under `ai-prompts/` (planning, design, implementation, debugging, testing, code-review, documentation). Detailed workflow narrative: `tool-workflow.md`.

**Human oversight:** AI-generated code was validated via Maven builds, JUnit tests, local AEM deploy, and acceptance-criteria comparison. Several AI suggestions were corrected or rejected when runtime evidence disagreed (e.g., CSRF requirement, incorrect JCR node-type check, MCP port).

## Screenshots / Demo Notes

**Dashboard URL (Author):**  
`http://localhost:6502/content/ai-practical-assessment/us/en/ticket-system.html`

**Demo flow:**

1. Log in to AEM Author as a seeded user in group `ai-practical-assessment` (see `spec.md` for user IDs and assessment password)
2. **List tab** — view tickets; use keyword search and status dropdown filter
3. **New Ticket tab** — create a ticket with title, description, priority, optional assignee
4. **Ticket Detail tab** — select a ticket from List; edit fields, change status via allowed transition buttons, add comments
5. Verify unauthenticated or non-group API calls return 401/403

**Deploy commands:**

```bash
mvn clean install                              # full build + unit tests
mvn clean install -PautoInstallSinglePackage   # deploy to Author (port 6502)
mvn clean install -PautoInstallSinglePackagePublish  # deploy to Publish (port 6503)
```

Screenshots are not embedded in this document; capture List, Create, Detail, status transition, comment thread, and validation error states during demo.

## Known Limitations

- **No ticket or comment delete** — only create, read, update, and list operations exist
- **No pagination** — list endpoint returns all matching tickets; may not scale for large volumes
- **No Swagger/OpenAPI** — API contract documented in `api-contract.md` only
- **Author-only ticket storage** — no replication to Publish; ticket servlets run on Author `/bin`
- **No ticket-specific Dispatcher rules** — standard archetype dispatcher config; `/bin/*` filter allow is commented out in defaults
- **No email notifications** — out of scope per `test-strategy.md`
- **Frontend/backend minor drift** — `types.ts` includes `Critical` priority (backend allows only Low/Medium/High); frontend create validation does not require description while backend does (V-C2)
- **Phase 8 verification incomplete** — full deploy smoke-test and JCR restart persistence not formally checked off in `task.md`
- **No frontend automated tests** — Vitest not set up

## Future Improvements

- Add **pagination** (`offset` / `limit` or cursor-based) to the list endpoint and List tab
- Implement **ticket delete** (and optionally comment delete) with appropriate ACL and audit considerations
- Add **Publish replication** or headless content-delivery strategy if tickets must be readable outside Author
- Configure **Dispatcher** rules if ticket APIs or dashboard must be served through the publish/dispatcher tier
- Add **servlet integration tests** and `it.tests` HTTP coverage for the REST contract
- Set up **Vitest** for frontend validation and tab-navigation tests
- Resolve frontend/backend drift (`Critical` priority, description required on create)
- Add **sorting** (e.g., by `updatedAt` descending) to the ticket list
- Extend filters (priority, assignee, date range) if product requirements grow
- Consider **email or Inbox notifications** on status change or assignment
