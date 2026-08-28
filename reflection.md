# Reflection

## What I Built

I built a Support Ticket Management System on AEM as a Cloud Service: tickets and comments persist in JCR under `/content/ticket-system`, domain logic lives in OSGi services and JSON servlets at `/bin/ai-practical-assessment/tickets`, and the UI is a Vue 3 SPA mounted on a single AEM page (`/content/ai-practical-assessment/us/en/ticket-system`) with List, Create, and Detail tabs—no Vue Router.

The backend enforces a ticket status state machine (Open → In Progress | Cancelled; In Progress → Resolved | Cancelled; Resolved → Closed), a full validation matrix (V-C*, V-U*, V-S*, V-M*, V-F*, V-A*), keyword search, and assignee lookup from group `ai-practical-assessment`. The frontend uses Tailwind v4 design tokens, CSRF-protected mutating API calls, and shared error components. I added JUnit 5 coverage for the state machine, validator scenarios, and list/search regression tests after real runtime bugs.

Phase 8 in `task.md` (full Maven deploy, smoke test as seeded users, JCR persistence after restart) is still unchecked. I would not call the project “production-ready” without closing that loop and fixing the FE/BE drift noted in `code-review-notes.md`.

## How I Used AI (across the lifecycle)

I used **Cursor** as the primary tool across the whole lifecycle, not just for code generation.

**Requirements and planning:** I started from `AEM-Ticket-System.md` and had Cursor help produce `requirements-analysis.md`, `spec.md`, `task.md`, `data-model.md`, `api-contract.md`, `acceptance-criteria.md`, and related artifacts before writing application code. That forced explicit decisions—single-page SPA tabs, thin Sling Models only, MCP-seeded users, and numbered validation IDs—instead of discovering gaps mid-implementation.

**Design:** Cursor helped lock architecture in `design-notes.md` (HTL mount → Vue → servlets → OSGi → JCR) and the state-machine diagram. I rejected suggestions that conflicted with scope, such as Vue Router or business logic in Sling Models.

**Implementation:** I executed `task.md` phase by phase (Tailwind toolchain, JCR foundation, core services, servlets, HTL component, Vue tabs). Each phase was a narrow prompt with `@task.md` and module constraints, not “build the whole app.”

**Testing:** Cursor generated tests from the V-* matrix—especially `TicketStateMachineServiceImplTest` and `TicketValidatorTest`—and I used failing runs (e.g. Mockito strict stubbing) to tighten tests.

**Debugging:** When runtime behavior disagreed with expectations, I used Debug mode and MCP against local Author. Cursor helped form hypotheses; I insisted on evidence before accepting fixes.

**Code review:** A later pass produced `code-review-notes.md` comparing implementation to `acceptance-criteria.md`. That surfaced drift I had not caught in day-to-day phase execution.

I also maintained `ai-prompts/` per the prompt-history rule so decisions (accepted, changed, rejected) are traceable, not buried in chat.

## What AI Helped With Most

AI helped most where the problem space was **large, structured, and repetitive**:

1. **Turning a brief into a traceable spec** — Ten planning docs and a phased checklist gave every later prompt a single source of truth.
2. **Boilerplate at scale** — DTOs, servlet routing, Vue tab shells, validation message mapping, and dozens of JUnit cases aligned to V-* IDs would have taken much longer by hand.
3. **Debugging with a hypothesis** — For the empty list/search bug, Cursor quickly correlated “detail GET works, list empty” with `TicketServiceImpl.listTickets()` filtering on `jcr:primaryType` instead of the ticket `id` property. For the 403 on create, it pointed to Granite CSRF before I wasted time on servlet ACLs.
4. **AEM conventions** — Rules and skills kept package paths, component layout, and “thin model” boundaries consistent across `core`, `ui.apps`, and `ui.frontend`.

Less valuable was AI’s first guess at **which local AEM instance** to query—see below.

## What AI Got Wrong

I am being deliberate about honesty here; a polished narrative would skip these.

**Wrong AEM port (I had to correct Cursor).** Early verification assumed the archetype-default Author on **port 4502**. My MCP config and `pom.xml` deploy target **6502** (Cloud Service SDK Author). Cursor reported paths like `/apps/core` on 4502; on 6502, Core Components live under `/libs/core/wcm/components`. Until I corrected the port in a follow-up prompt, answers were misleading. That is documented in `ai-prompts/debugging.md` and `debugging-notes.md` Issue 3. **Lesson:** environment facts belong in rules or the first message; do not let the model default to 4502.

**List/search empty while detail worked (AI-generated assumption).** `listTickets()` originally skipped children unless `jcr:primaryType` matched `nt:unstructured`, but Sling `resolver.create()` produced nodes that did not always match. Detail worked via `id` property; list did not. Cursor helped fix it once we had runtime evidence, but the bad type gate was the kind of “looks correct in code review” mistake AI introduces when the data model doc says unstructured but runtime nodes differ.

**Frontend/backend drift (missed in phase execution).** A later review found the frontend exposes **Critical** priority and treats **description** as optional while the backend allows only Low/Medium/High and requires description (V-C2/V-U2). Cursor had generated both sides against the same `task.md` matrix; I did not catch the inconsistency until a structured review. AI is weak at cross-file consistency unless you explicitly validate the matrix end-to-end.

**Overconfidence in completeness.** `tool-workflow.md` and `acceptance-criteria.md` reference `TicketDashboardModelTest`, but that test class is not in the repo. Cursor (and I) should not claim coverage that was never committed. Same for unchecked Phase 8 deploy/smoke tasks while `README.md` says “complete.”

## How I Validated AI Output

I did not trust “it compiles” as done. My validation loop:

1. **Build** — `mvn clean install` for `core` / full reactor; `npm run prod` in `ui.frontend` after Tailwind v4/PostCSS issues (Node 20 pin in root `pom.xml`).
2. **Unit tests** — `mvn test` for state machine, validator, and `TicketServiceImpl` list/search regressions (including `sling:Folder` children).
3. **Deploy to Author 6502** — Bundle/content package install; confirm OSGi active and HTL renders `data-api-base`.
4. **Runtime smoke** — Log in as seeded users; create ticket (after CSRF fix); list, search, filter, update, status transition, comment; confirm JCR nodes under `/content/ticket-system`.
5. **Acceptance cross-check** — Phase 10 walk through V-* IDs in `acceptance-criteria.md` vs code and tests.
6. **Reject or correct** — Wrong port, wrong content node depth for `ticket-dashboard`, missing model package export—each fix was driven by observed failure, not AI assertion.

When AI suggested broad refactors or extra skills (e.g. auto-routing to `authoring-analysis`), I rejected them to keep the assessment scope tight.

## What I Would Improve Next

1. **Close Phase 8** — Full package deploy, smoke test as each seeded user, and verify ticket data survives Author restart; then update `task.md` and README honestly.
2. **Fix FE/BE validation drift** — Remove `Critical` priority from the Vue app or add it to the backend; make description required on create/update in `validation.ts` and the UI; align `mapApiError` strings with backend V-A* / not-found messages.
3. **Harden edges** — Surface `listUsers` failures instead of an empty assignee dropdown; validate `ticketId` path segments; use `ErrorDto` consistently for 405/malformed JSON.
4. **Tests** — Add `TicketDashboardModelTest` or remove the claim; servlet/API tests for auth paths; Vitest for tab navigation and error banners if frontend tests become in scope.
5. **Git discipline** — This repo landed as essentially one commit, which made `debugging-notes.md` reconstruct incidents from docs instead of `git log`. I would use smaller commits per phase/fix in a real project.
6. **Publish path** — No documented smoke test on Publish (6503) or Dispatcher; worth doing before calling deployment story complete.

## Reusable Workflow (prompts, rules, specs, templates)

What I would reuse on the next AEM project:

**Specs before code.** Brief → `requirements-analysis.md` → `task.md` with numbered phases and validation IDs → implement one phase per session. The chain requirement ID → design → code → test → acceptance is the main reusable asset.

**`.cursor/rules/` as persistent context.** This is the mechanism that made Cursor repeatable across sessions:

| Rule | Role |
|------|------|
| `aem-project-conventions.mdc` | Module paths, naming, package `com.ttn.practical.assessment`, “no business logic in HTL” |
| `aem-java-sling-models.mdc` | Model adaptables, injection, no raw JCR in models |
| `aem-htl-templates.mdc` / `aem-dialog-xml.mdc` / `aem-osgi-config.mdc` | Component and config patterns |
| `aem-vue-frontend.mdc` | Vue 3 Composition API, clientlib bundle, no full-page router |
| `aem-skills-router.mdc` | Route prompts to `.agents/skills/` (create-component, analyze-and-plan, code-assessment, etc.) |
| `ai-prompt-history.mdc` | Classify prompts into `ai-prompts/*.md` with Accepted / Changed / Rejected / Why |

Always-applied rules beat re-pasting conventions every chat. I would add an explicit **local environment** rule (Author 6502, Publish 6503, MCP URL) after the port mistake.

**Prompt patterns that worked.**

- `@task.md` — “Complete Phase N only; do not start Phase N+1.”
- “Backend validation is authoritative; FE must match V-* messages.”
- “Smallest fix proven by runtime evidence; remove debug logging after.”
- Debug: “POST returns 403 before servlet runs—check CSRF, not ACL.”

**Templates.** `task.md` checklist, `api-contract.md` error shape, `debugging-notes.md` / `code-review-notes.md` for post-hoc honesty, and this reflection template for assessment closure.

**What I would not reuse blindly.** Treating AI output as integrated without a matrix pass; assuming default AEM ports; claiming test coverage from planning docs without files in `src/test`.
