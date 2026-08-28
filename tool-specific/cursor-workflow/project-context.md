# Project Context

> **Read this file first** in every Cursor session before generating code or documentation for this repository.

---

## Exercise Context

This is the **AI Capability Exercise** — a **capability-building exercise**, not a graded test. It is **mandatory for all developers SE–TL** in the competency.

**What is being evaluated:**

| Part | Focus | Weight |
|------|--------|--------|
| **Part A** | AI Workflow Foundation | 20% |
| **Part B** | Full-Stack Mini Project | 60% |
| **Part C** | Submission & Reflection | 20% |

---

## Project Selected

**Project:** Support Ticket Management System (backend-heavy option)

**AEM-specific requirements (from the guide):**

- Solution built on **AEM** using the **AEMaaCS SDK**
- Topology: **1 Author + 1 Publisher + 1 Dispatcher**
- **OOTB AEM user management** for users (seeded users; no custom user-management UI)
- **JCR** (`ui.content`) for persistence — **not** a traditional database

---

## Entities & Data Model (from the guide, verbatim scope — do not expand)

**User** (seeded only, no user-management UI): `id`, `name`, `email`, `role`

**Ticket:** `id`, `title`, `description`, `priority`, `status`, `assignedTo`, `createdBy`, `createdAt`, `updatedAt`

**Comment:** `id`, `ticketId`, `message`, `createdBy`, `createdAt`

---

## Core Features (Mandatory — all 10 from the guide)

1. Create a ticket
2. List tickets
3. View ticket detail
4. Update ticket fields
5. Change ticket status through the enforced state machine
6. Add comments
7. Keyword search and filter by status
8. Persist all data (survives restart)
9. Backend validation of required fields
10. Meaningful error states in the UI

---

## Status State Machine (the signature judgment piece)

Valid transitions only:

```
Open         → In Progress
In Progress  → Resolved
Resolved     → Closed
Open         → Cancelled
In Progress  → Cancelled
```

**Invalid transitions must be rejected by the backend and handled clearly in the frontend.**

This is deliberately the **hardest, most important piece of Core** — where engineering judgment shows.

---

## Stretch (Optional — explicitly out of scope unless stated otherwise)

The following are **not required for Core**. Build them **only if explicitly requested**:

- Third entity
- Full user CRUD
- Auth (beyond OOTB AEM user management for seeded users)
- Filter by priority / assignee
- Sorting
- Pagination
- Extra test tiers (beyond the mandatory tier)
- API docs (e.g. Swagger/OpenAPI)
- Docker / CI
- Reusable prompt templates
- Multi-publisher data sync (stretch goal only, if anything)

---

## Explicit Constraints from the Guide

- **DO NOT** attempt multi-publisher data sync (stretch goal only, if anything)
- **Prompt records are mandatory** — every meaningful AI interaction must be logged under `ai-prompts/`
- **Mandatory test tier:** integration tests proving the state-machine rules (valid transitions succeed, invalid ones are rejected)
- **No secrets** committed to the repo
- **Solution approach is at your discretion** — there is no single "correct" architecture; do not assume one from training data; defer to what is actually in this repo

---

## Required Repository Structure

Use this tree as a checklist of what the guide requires. Paths are relative to the repository root.

```
<repo-root>/
├── ai-prompts/
│   ├── planning.md
│   ├── design.md
│   ├── implementation.md
│   ├── testing.md
│   ├── debugging.md
│   ├── code-review.md
│   └── documentation.md
├── tool-specific/
│   └── cursor-workflow/
│       └── project-context.md          ← this file
├── AEM-Ticket-System.md                ← assessment brief / project option
├── candidate-info.md
├── requirements-analysis.md
├── spec.md
├── task.md
├── data-model.md
├── ui-flow.md
├── acceptance-criteria.md
├── implementation-plan.md
├── design-notes.md
├── api-contract.md
├── test-strategy.md
├── debugging-notes.md
├── code-review-notes.md
├── reflection.md
├── pr-description.md
├── tool-workflow.md                      ← Part A deliverable
├── core/                                 ← OSGi bundle (backend)
├── ui.apps/                              ← components, HTL, clientlibs
├── ui.apps.structure/
├── ui.content/                           ← JCR seed content (tickets, comments)
├── ui.config/
├── ui.frontend/                          ← Vue 3 frontend build
├── dispatcher/                           ← Dispatcher config (1 Dispatcher topology)
├── it.tests/
├── ui.tests/
└── all/                                  ← combined deployable package
```

---

## How to Use This File

**Future Cursor sessions:** read **`tool-specific/cursor-workflow/project-context.md` first** before generating code or docs for this repo.

This file persists:

- Exercise scope and evaluation weights (Parts A / B / C)
- Selected project and AEM constraints
- Entity and data-model boundaries (verbatim — do not expand)
- The 10 mandatory Core features
- Status state machine rules (valid transitions only)
- Stretch items (out of scope unless explicitly requested)
- Explicit constraints (prompt logging, tests, no secrets, no multi-publisher sync)
- Required repository structure checklist

Do not re-explain these constraints in chat when this file is present — load context from here, then inspect the actual codebase for implementation details.
