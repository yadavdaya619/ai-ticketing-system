# Implementation Tasks

This file is the delivery checklist. Tasks remain unchecked until implementation and verification are complete.

## Phase 0 — Confirm Decisions

Locked 2026-08-24 in `requirements-analysis.md` and `spec.md`. Do not reopen during implementation.

- [x] Assignee list is group `ticket-agents` only (max 100); no `/home/users` scan.
- [x] Any authenticated user may create, edit, assign, comment, and transition any ticket.
- [x] Title 1–150; description 1–4000; comments plain text 1–2000, immutable.
- [x] Search is case-insensitive **title** via `titleLower`; status is exact; page size 20 (max 50).
- [x] Closed and Cancelled reject field updates; Closed allows comments; Cancelled does not.
- [x] No deletion, notifications, audit log, or i18n.
- [x] Vue hash routing on the dashboard page.
- [x] Write `api-contract.md` from the locked API shape in `spec.md`. ✓ Created at `docs/api-contract.md`.

## Phase 1 — Remove Remaining Samples

- [x] Remove unused Hello World Java samples and tests.
- [x] Remove unused sample servlet, scheduler, and resource listener.
- [x] Remove the `helloworld` component.
- [x] Remove remaining CIF pages, client libraries, configurations, and documentation.
- [x] Remove the unused `ui.frontend.react.forms.af` module from the reactor after confirming no required package references it.
- [x] Run `mvn clean install` after cleanup.

## Phase 2 — Domain and State Machine

- [x] Add ticket status and priority enums.
- [x] Add immutable ticket, comment, and paged-result domain models/DTOs.
- [x] Implement the transition policy as a pure Java component.
- [x] Add tests for every allowed transition.
- [x] Add tests for every disallowed, terminal, repeated, and null transition.
- [x] Add tests that field updates fail on Closed and Cancelled.
- [x] Add tests that comments fail on Cancelled and succeed on Closed.
- [x] Add backend field validation and unit tests (including `titleLower`).

## Phase 3 — JCR Persistence

- [x] Define the ticket and comment resource mapping.
- [x] Add the packaged `/content/ai-ticketing-system/data/tickets` root.
- [x] Create a least-privilege service user and mapping.
- [x] Implement create, read, update, search, and comment repository operations.
- [x] Persist `titleLower` on create and title update.
- [x] Enforce bounded pagination with a maximum of 50.
- [x] Implement optimistic concurrency using `revision`.
- [x] Validate assignee references against `ticket-agents` members only.
- [x] Add AEM Mock tests for persistence mapping and failure cases.
- [x] Add Oak index in `ui.apps` for `status`, `titleLower`, and `updatedAt`.

## Phase 4 — Application Services

- [x] Implement ticket orchestration service.
- [x] Implement comment service.
- [x] Implement eligible-user lookup from group `ticket-agents` (cap 100, no user-tree query).
- [x] Generate IDs, creator identities, and timestamps only on the backend.
- [x] Normalize repository and validation failures into stable application errors.
- [x] Add service-level tests for not found, conflict, invalid assignee, and commit failure.

## Phase 5 — JSON API

- [x] Package API resource nodes below `/content/ai-ticketing-system/api`.
- [x] Implement resource-type servlets for list, create, item, status, comments, and users.
- [x] Parse suffix ticket IDs safely.
- [x] Require JSON content types for mutations.
- [x] Return consistent success and error payloads.
- [x] Enforce authentication and CSRF protection.
- [x] Add servlet tests for status codes, validation, and authorization.
- [x] Add Dispatcher allow rules for exact API paths and required methods.
- [x] Disable caching for personalized API responses.

## Phase 6 — AEM Component and Page

- [x] Create the `ticket-dashboard` component definition.
- [x] Add an HTL mount element with safe configuration.
- [x] Add the component to the appropriate template policy.
- [x] Create `/content/ai-ticketing-system/us/en/tickets`.
- [x] Verify direct page access and component client-library loading.

## Phase 7 — Vue 3 and Tailwind

- [ ] Add Vue 3, TypeScript integration, and Vue Router in **hash** mode to `ui.frontend`.
- [ ] Add Tailwind using the existing frontend build pipeline.
- [ ] Configure client-library generation as `clientlib-ticketing`.
- [ ] Implement dashboard, create, and detail hash routes (`#/tickets`, `#/tickets/new`, `#/tickets/:ticketId`).
- [ ] Implement reusable loading, empty, validation, conflict, forbidden, and server-error states.
- [ ] Implement ticket list, keyword search, status filter, and pagination.
- [ ] Implement create and update forms.
- [ ] Implement assignee dropdown from the users API.
- [ ] Implement valid status-action controls from backend-provided state; hide editors on Closed/Cancelled.
- [ ] Implement comment list and add-comment form; hide comment form on Cancelled.
- [ ] Implement CSRF-aware API client and request timeouts.
- [ ] Add frontend component and routing tests.

## Phase 8 — End-to-End Verification

- [ ] Add integration tests for create, read, update, transition, and comment APIs.
- [ ] Add Cypress smoke test for the mandatory user flow.
- [ ] Verify persistence across an AEM restart.
- [ ] Verify concurrent updates return `409` without lost data.
- [ ] Verify invalid status transitions and read-only terminal tickets are rejected by the backend and shown clearly in the UI.
- [ ] Seed AEM group `ticket-agents` and confirm the assignee dropdown stays within 100 members.
- [ ] Verify no secrets, personal data, or comment text are written to logs.
- [ ] Run frontend lint, type checks, tests, and production build.
- [ ] Run `mvn clean install`.
- [ ] Validate Dispatcher configuration.

## Phase 9 — Documentation and Review

- [ ] Complete `acceptance-criteria.md`.
- [ ] Complete `implementation-plan.md`.
- [ ] Complete `design-notes.md`.
- [ ] Complete `api-contract.md`.
- [ ] Complete `test-strategy.md`.
- [ ] Record fixes in `debugging-notes.md`.
- [ ] Record review outcomes in `code-review-notes.md`.
- [ ] Complete `candidate-info.md`, `reflection.md`, and `pr-description.md`.
- [ ] Capture screenshots and known limitations.
