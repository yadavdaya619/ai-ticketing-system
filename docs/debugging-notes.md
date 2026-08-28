# Debugging Notes — AEM Support Ticket System

## Evidence limitations (read this first)

This repository has **one Git commit** on `master`:

| Commit | Message | Date |
|--------|---------|------|
| `d289218` | AI Practical Assessment Completed | 2025-08-25 |

There are **no incremental error-fix commits** to trace. Every issue below is reconstructed from:

- [`tool-workflow.md`](./tool-workflow.md) §6 and §8 (runtime debugging narrative)
- [`ai-prompts/debugging.md`](./ai-prompts/debugging.md) (AEM port correction)
- Regression tests and current source (e.g. `TicketServiceImplTest`, `api.ts`)
- Content/component structure under `ui.content` and `ui.apps`

**Not found in this repo (do not assume these were debugged here):**

| Area | Status |
|------|--------|
| **Ticket status state machine (V-S\*)** | Implemented and unit-tested proactively (`TicketStateMachineServiceImpl`, `TicketStateMachineServiceImplTest`). No post-incident debugging record. |
| **Backend validation (V-C\*, V-U\*, V-M\*, V-F\*, V-A\*)** | Built to the validation matrix in [`task.md`](./task.md); no separate “validation was broken” incident documented except Issue 2 (list/search), which was a listing bug rather than validator logic. |
| **Dispatcher config** | Archetype-default `dispatcher` module only (`filters.any` adds component JSON / webmanifest allows). No documented runtime or deploy failure. |
| **Replication** | ACLs explicitly omit replication rights (`_rep_policy.xml`, `content/ticket-system/.content.xml` comment). No replication-agent or publish-path debugging trail. |

If you have **local chat logs, branch history, or intermediate commits** from development, sharing those would let this file be updated with commit SHAs and exact before/after diffs.

---

## Issue 1: POST ticket creation returned 403 before servlet ran

### Problem
Creating a ticket from the Vue Create tab failed with **HTTP 403**. Detail GET and auth checks appeared healthy: the AEM session was authenticated and the user was in group `ai-practical-assessment`, but the POST never reached `TicketServlet`.

### How I Investigated
- Instrumented the frontend request/response path and servlet entry logging.
- Confirmed auth and group membership were not the cause.
- Observed 403 returned **before** servlet code executed — consistent with AEM’s Granite CSRF filter blocking mutating requests without a token.

### How AI Helped
- Cursor suggested checking AEM CSRF requirements for `/bin/*` POST/PUT/DELETE rather than re-debugging servlet ACLs.
- Proposed fetching `/libs/granite/csrf/token.json` and sending the `CSRF-Token` header on mutating calls.

### What I Validated
- After adding CSRF handling, POST create returned **201** with a persisted ticket in JCR.
- Mutating endpoints (`updateTicket`, `changeStatus`, `addComment`) use the same `req()` helper.

### Final Fix
`ui.frontend/src/main/webpack/site/ticket/api.ts` — `getCsrfToken()` fetches the Granite token; `req()` attaches `CSRF-Token` on POST/PUT/PATCH/DELETE. Requests keep `credentials: 'same-origin'` for cookie-based AEM sessions.

**Evidence:** [`tool-workflow.md`](./tool-workflow.md) §8; [`api.ts`](./ui.frontend/src/main/webpack/site/ticket/api.ts); [`README.md`](./README.md) (CSRF note).

---

## Issue 2: List and search returned no tickets while detail GET worked

### Problem
After creating tickets, **GET by ID** returned the ticket and JCR contained the node under `/content/ticket-system`, but **list/search** returned an empty `items` array.

### How I Investigated
- Compared working detail path (`requireTicket` by path + `id` property) vs failing list path (`listTickets` iterating children).
- Traced the mismatch to `TicketServiceImpl.listTickets()` filtering children by **JCR primary node type** (e.g. expecting `nt:unstructured` while Sling `resolver.create()` produced a different type such as `sling:Folder`).
- [`data-model.md`](./data-model.md) and [`TicketConstants.java`](./core/src/main/java/com/ttn/practical/assessment/core/ticketsystem/constants/TicketConstants.java) document tickets as unstructured nodes, but runtime nodes did not always match the assumed type gate.

### How AI Helped
- Cursor correlated “detail works, list empty” with the list implementation rather than ACL or servlet routing.
- Recommended removing the primary-type gate and identifying tickets by the presence of the `id` property (same signal `requireTicket` uses).

### What I Validated
- List tab showed created tickets after the fix.
- Keyword search (case-insensitive title match) and status filter behaved correctly.
- Added regression tests with `jcr:primaryType = sling:Folder` to ensure listing does not depend on node type.

### Final Fix
`TicketServiceImpl.listTickets()` now skips only children **without** `TicketConstants.PROP_ID`, instead of checking `jcr:primaryType`:

```45:47:core/src/main/java/com/ttn/practical/assessment/core/ticketsystem/service/impl/TicketServiceImpl.java
        for (Resource child : root.getChildren()) {
            ValueMap vm = child.getValueMap();
            if (!vm.containsKey(TicketConstants.PROP_ID)) continue;
```

Regression coverage: `TicketServiceImplTest.listsTicketWithoutDependingOnPrimaryNodeType`, plus search and status-filter tests.

**Evidence:** [`tool-workflow.md`](./tool-workflow.md) §6, §8; [`TicketServiceImplTest.java`](./core/src/test/java/com/ttn/practical/assessment/core/ticketsystem/TicketServiceImplTest.java).

---

## Issue 3: MCP / local Author queried on wrong port (4502 vs 6502)

### Problem
Verification against AEM returned misleading results: `/apps/core` appeared missing, and paths differed from expectations when the agent used the **default Quickstart on port 4502** instead of the **Cloud Service Author on port 6502** configured for this project.

### How I Investigated
- Compared responses from `localhost:4502` vs `localhost:6502`.
- Read MCP configuration (`.cursor/mcp.json` / project MCP settings) and [`pom.xml`](./pom.xml) deploy targets (`6502` author, `6503` publish).
- On `6502`, Core Components live under `/libs/core/wcm/components`, not `/apps/core`.

### How AI Helped
- Initial assumption used archetype-default port `4502`; follow-up prompt to use MCP-configured port led to re-query on `6502`.
- Documented the correction in [`ai-prompts/debugging.md`](./ai-prompts/debugging.md).

### What I Validated
- MCP-backed tools and manual checks targeted `http://localhost:6502`.
- Component and package paths matched the Cloud Service SDK instance.

### Final Fix
Process/config correction: treat **6502** as the Author for this assessment (see [`ai-prompts/implementation.md`](./ai-prompts/implementation.md) MCP entry and [`tool-workflow.md`](./tool-workflow.md) §1). No application code change.

**Evidence:** [`ai-prompts/debugging.md`](./ai-prompts/debugging.md); [`ai-prompts/implementation.md`](./ai-prompts/implementation.md) (port `6502`).

---

## Issue 4: Ticket dashboard page rendered without the Vue SPA mount

### Problem
The `ticket-dashboard` component existed in `ui.apps`, but the dashboard page at `/content/ai-practical-assessment/us/en/ticket-system` did not show the ticket UI — the Vue mount point was absent from the rendered page tree.

### How I Investigated
- Confirmed the component definition and clientlib were deployed.
- Inspected the page content node structure in CRX/Package Manager against the editable template’s expected hierarchy (`root` → nested `container` components).

### How AI Helped
- Identified that the content node for `ticket-dashboard` had to sit at **`root/container/container`** under the `page-content` template, not as a sibling at the wrong depth.

### What I Validated
- Page rendered `#ticket-app` (or equivalent mount) and Vue tabs loaded after content package install.
- Final structure is in seed content:

```18:32:ui.content/src/main/content/jcr_root/content/ai-practical-assessment/us/en/ticket-system/.content.xml
        <root
            jcr:primaryType="nt:unstructured"
            sling:resourceType="ai-practical-assessment/components/container"
            layout="responsiveGrid">
            <container
                ...
                    <ticket-dashboard
                        jcr:primaryType="nt:unstructured"
                        sling:resourceType="ai-practical-assessment/components/ticket-dashboard"/>
```

### Final Fix
Placed the `ticket-dashboard` component node in the correct nested container path in `ui.content/.../ticket-system/.content.xml`.

**Evidence:** [`tool-workflow.md`](./tool-workflow.md) §6.

---

## Issue 5: HTL could not adapt `TicketDashboardModel`

### Problem
Dashboard HTL (`ticket-dashboard.html`) uses `data-sly-use.model="com.ttn.practical.assessment.core.ticketsystem.models.TicketDashboardModel"`, but the model failed to resolve at runtime — `data-api-base` was missing and Vue had no servlet base path.

### How I Investigated
- Checked OSGi bundle state and HTL error logs for “cannot adapt” / class not found.
- Verified the model class existed in `core` but its package was not visible to Sling Models in the deployed bundle.

### How AI Helped
- Pointed to OSGi **package export** for `com.ttn.practical.assessment.core.ticketsystem.models` and the archetype’s BND `ModelsScannerPlugin` / `-exportcontents` pattern.

### What I Validated
- HTL rendered `data-api-base="/bin/ai-practical-assessment/tickets"`.
- Vue API client used the attribute instead of a hardcoded path.

### Final Fix
Ensure the `ticketsystem.models` package is exported from the core bundle. The root [`pom.xml`](./pom.xml) BND config exports versioned packages and registers `ModelsScannerPlugin`:

```173:182:pom.xml
# export all versioned packages except for conditional ones
-exportcontents: ${removeall;${packages;VERSIONED};${packages;CONDITIONAL}}
...
-plugin org.apache.sling.bnd.models.ModelsScannerPlugin
```

Thin model: [`TicketDashboardModel.java`](./core/src/main/java/com/ttn/practical/assessment/core/ticketsystem/models/TicketDashboardModel.java).

**Evidence:** [`tool-workflow.md`](./tool-workflow.md) §6; [`ticket-dashboard.html`](./ui.apps/src/main/content/jcr_root/apps/ai-practical-assessment/components/ticket-dashboard/ticket-dashboard.html).

---

## Issue 6: Tailwind v4 frontend build failed (PostCSS / Node compatibility)

### Problem
`npm run prod` / Maven frontend build failed when wiring **Tailwind CSS v4** with PostCSS and Webpack — not a runtime AEM bug, but it blocked clientlib generation for the dashboard.

### How I Investigated
- Ran `ui.frontend` build and read PostCSS / `@tailwindcss/oxide` errors.
- Compared Node version against Tailwind v4 requirements.

### How AI Helped
- Adjusted PostCSS loader config to use `@tailwindcss/postcss` (see [`webpack.common.js`](./ui.frontend/webpack.common.js)).
- Pinned **Node 20 LTS** in root [`pom.xml`](./pom.xml) (`frontend-maven-plugin`) for reproducible Maven builds.

### What I Validated
- `npm run prod` succeeded; `clientlib-site` CSS emitted to `ui.apps`.
- Dashboard styles (slate/teal tokens) applied on Author.

### Final Fix
Dedicated `.css` rule with `postcss-loader` + `@tailwindcss/postcss` + `autoprefixer`; Tailwind entry via `site/tailwind.css` imported from `main.ts`; Node `v20.19.0` pinned in POM.

**Evidence:** [`tool-workflow.md`](./tool-workflow.md) §6; [`webpack.common.js`](./ui.frontend/webpack.common.js); [`pom.xml`](./pom.xml) Node comment.

---

## Related: test harness cleanup (not a production defect)

**Mockito strictness in `TicketValidatorTest`:** Running the full validator test suite surfaced **unused stubbing** under Mockito’s strict mode. Fix: `@MockitoSettings(strictness = Strictness.LENIENT)` on the test class ([`TicketValidatorTest.java`](./core/src/test/java/com/ttn/practical/assessment/core/ticketsystem/TicketValidatorTest.java)). This improved test reliability; it did not change production validation behavior.

**Evidence:** [`tool-workflow.md`](./tool-workflow.md) §7.

---

## What would strengthen this document

| Missing artifact | Why it matters |
|------------------|----------------|
| Pre-squash Git history or feature branches | Per-fix commits, diffs, and blame for Issues 1–2 |
| AEM error.log excerpts | CSRF 403 and HTL adaptation stack traces |
| Dispatcher validate/deploy logs | Any publish-path or `/bin` filter issues (none documented today) |
| Replication / publish smoke notes | Whether tickets or dashboard were verified on 6503 + Dispatcher |
| `TicketDashboardModelTest` source | Referenced in [`acceptance-criteria.md`](./acceptance-criteria.md) but **not present** in the current tree — may have been planned or lost in the single-commit snapshot |
