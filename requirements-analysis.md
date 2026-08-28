# Requirement Analysis

## Selected Project Option

Support Ticket Management System implemented on AEM as a Cloud Service, with AEM/JCR as the persistence layer and Vue 3 plus Tailwind CSS for the user interface.

## My Understanding

Authenticated internal users need a dashboard where they can create, find, inspect, update, assign, comment on, and progress support tickets. AEM provides the page, authentication, users, backend APIs, and JCR persistence. Vue 3 renders the interactive application inside an AEM component.

The backend owns validation and workflow rules. The frontend may guide users, but it must not be the authority for ticket status transitions or persisted values.

## Functional Requirements

1. Display the ticket dashboard on an AEM page under `/content/ai-ticketing-system/us/en/tickets`.
2. Create tickets with required title, description, and priority fields.
3. Generate the ticket ID, creator, creation time, and update time on the backend.
4. List tickets with bounded pagination.
5. Open a ticket detail view without leaving the dashboard application.
6. Update title, description, priority, and assignee on Open, In Progress, and Resolved tickets only.
7. Populate the assignee selector from members of the AEM group `ticket-agents` (maximum 100).
8. Enforce these status transitions:
   - Open to In Progress or Cancelled
   - In Progress to Resolved or Cancelled
   - Resolved to Closed
9. Reject every transition not explicitly listed above.
10. Add and list comments. Comments are allowed on Closed tickets and rejected on Cancelled tickets.
11. Search tickets by keyword against **title only** (case-insensitive).
12. Filter tickets by exact status.
13. Persist tickets and comments in JCR so they survive restarts.
14. Show actionable loading, empty, validation, conflict, authorization, and server-error states.
15. Support in-page routing for dashboard, create, and ticket-detail views using Vue **hash** routes so refresh does not require Dispatcher rewrites.

## Non-Functional Requirements

- Use Java 21 and the AEM Cloud Service SDK already configured by the project.
- Store mutable runtime data only below `/content`; never write to `/apps`, `/libs`, or `/oak:index` at runtime.
- Use resource-type Sling servlets and JSON responses.
- Validate all input on the backend, including lengths, enum values, user references, and status transitions.
- Require authenticated requests and AEM CSRF protection for mutations.
- Apply least-privilege service-user access to the ticket data subtree.
- Use optimistic concurrency so one update cannot silently overwrite another.
- Return consistent error objects with an HTTP status, stable code, message, and optional field errors.
- Bound all repository queries and API page sizes (default 20, maximum 50); never use unlimited query results.
- List/search uses an Oak index on `status`, `titleLower`, and `updatedAt` deployed in `ui.apps`.
- Assignee lookup reads group membership only; never query the full `/home/users` tree.
- English UI only; no i18n dictionaries in v1.
- Escape output and avoid rendering user text as raw HTML.
- Log operational context without logging comment bodies, credentials, or other sensitive data.
- Provide unit tests for all valid and invalid status transitions.
- Keep the change set modular across `core`, `ui.apps`, `ui.content`, `ui.config`, `ui.frontend`, and `dispatcher`.

## Assumptions

- AEM authentication is required; anonymous ticket access is not supported.
- AEM users are seeded and managed through AEM's existing user administration.
- Ticket and comment IDs are server-generated UUIDs.
- Timestamps are stored in UTC and formatted in the browser.
- Comments are immutable plain text.
- Tickets are never deleted (hard or soft); Cancelled and Closed are the terminal outcomes.
- Ticket data is stored below `/content/ai-ticketing-system/data/tickets`.
- On save, the backend writes `titleLower` (trimmed, lowercased title) for indexed search.

## Locked Decisions

Decided 2026-08-24 for performance on AEM as a Cloud Service. These replace the previous product-owner questions.

| Topic | Decision |
|---|---|
| Assignee list | Members of group `ticket-agents` only, max 100, sorted by name. Seed the group in AEM (include `daya-user`). Do not iterate `/home/users`. |
| Authorization | Any authenticated AEM user may create, view, edit, assign, comment, and transition any ticket. No per-ticket ACLs. |
| Deletion | Not supported. No soft-delete flag. |
| Comments | Plain text, 1–2000 characters, immutable. Allowed when status is not `CANCELLED`. Rejected on Cancelled tickets. |
| Title / description | Title 1–150; description 1–4000. |
| Search | Case-insensitive match on **title** via `titleLower`. Description is not queried. Status filter is exact enum equality. |
| Pagination | Default page size 20; maximum 50. Sort by `updatedAt` descending. |
| Closed / Cancelled | Field updates and status changes are rejected. Closed: comments still allowed. Cancelled: no comments. |
| Audit history | None beyond `createdBy`, `createdAt`, `updatedAt`, and `revision`. |
| Notifications | None (no email, no Inbox). |
| Localization | English only. |
| SPA routing | Vue hash mode (`#/tickets`, `#/tickets/new`, `#/tickets/:ticketId`) on the single AEM page. |

## Edge Cases

- The requested ticket or comment parent no longer exists.
- Two users update the same ticket version concurrently.
- The assignee exists when the form opens but is removed or disabled before submission.
- A client submits a forged creator, timestamp, or status.
- A duplicate mutation is retried after a network timeout.
- A status update repeats the current status or skips a required state.
- Search text is blank, too long, or contains repository query metacharacters.
- A requested page is beyond the available result set.
- A comment is submitted while the parent ticket is being changed.
- JCR commit fails after validation.
- The user session expires while the Vue application is open.
- CSRF token retrieval or mutation validation fails.
- A client tries to update fields or status on a Closed or Cancelled ticket.
- A client tries to add a comment on a Cancelled ticket.
- The `ticket-agents` group is empty or the assignee is not a member.
