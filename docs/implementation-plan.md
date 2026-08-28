# Implementation Plan

## Overview

Build the Support Ticket System on **AEM as a Cloud Service**: JCR under `/content/ticket-system`, REST under `/bin/ai-practical-assessment/tickets`, Vue 3 + Tailwind SPA tabs on a **single** dashboard page `/content/ai-practical-assessment/us/en/ticket-system`. Seed five Employee users via AEM MCP into group `ai-practical-assessment` with least-privilege ACLs. Domain logic in OSGi services/servlets; thin Sling Models for Vue mount only. Enforce status state machine and shared FE/BE validation with custom error messages.

## Task Breakdown

Follow the numbered checklist in [task.md](./task.md) (Phases 1–10, items 1–60). Do not skip validation matrix tasks.

## Milestones

| Milestone | Phases | Outcome |
|-----------|--------|---------|
| M1 Tooling & design tokens | 1 | Tailwind + slate/teal theme in clientlib |
| M2 Data & users | 2–3 | JCR root + MCP-seeded users/group/ACLs |
| M3 Backend API | 4–5 | Services, state machine, validation, REST |
| M4 Dashboard SPA | 6–7 | One AEM page; List/Create/Detail tabs; FE validation |
| M5 Ship & prove | 8–10 | Deploy, restart persistence, JUnit 5 tests, AC check |

## AI Usage Plan

- Use project Cursor rules (Vue, Sling Models, dialogs, OSGi) and Adobe AEM skills where relevant (`create-component` for mount component, etc.).
- Drive implementation from [task.md](./task.md) one checkbox at a time.
- Keep secrets out of commits; seed password only in assessment docs.
- Log meaningful prompts under `ai-prompts/`.

## Risks

| Risk | Impact |
|------|--------|
| MCP `aem-cs-author` unavailable | User/group seeding blocked |
| Over-permissive ACLs | Security finding |
| Vue/Tailwind clientlib miswire | UI unstyled or not loading |
| State machine bugs | Invalid lifecycle / failed AC |
| Client-only validation | Bypass creates bad data |

## Mitigation

- Phase 3 starts with MCP health check; OOTB Security UI fallback for ACL/users if needed.
- Grant ACLs on **group** only; minimum privileges on `/content/ticket-system`.
- Verify `npm run prod` and clientlib categories early (Phase 1 + 6).
- Mandatory JUnit 5 tests for every valid/invalid transition before sign-off.
- Backend always re-validates (task 48); FE is UX only.

## Related docs

- [task.md](./task.md)
- [api-contract.md](./api-contract.md)
- [design-notes.md](./design-notes.md)
- [test-strategy.md](./test-strategy.md)
