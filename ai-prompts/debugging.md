# Debugging Prompt History

Append meaningful debugging / Debug-mode prompt entries below. Do not overwrite previous entries.

## 2026-08-04 — Verify `/apps/core` on MCP port

### Prompt
User reported `/apps/core` does not exist under apps; asked to verify. Later clarified MCP config uses port `6502`, not `4502`, and requested results from the MCP-configured instance.

### AI Response Summary
Confirmed `/apps/core` exists on port `4502` but does **not** exist on port `6502`. On `6502`, Core Components live under `/libs/core/wcm/components` (63 components). Explained two different AEM instances and why earlier answers used the wrong port.

### Accepted
- Verification against port `6502` per `mcp.json`
- Core Components path correction to `/libs/core/wcm/components` on that instance

### Changed
- Investigation target switched from default author `4502` to MCP port `6502`

### Rejected
None

### Why
MCP configuration is the source of truth for which AEM instance the agent should query.

## 2026-08-26 — Debugging notes from git history and code

### Prompt
Create `debugging-notes.md` at the repo root. Review the git commit history and any error-fix commits in this repo (especially around the ticket status state machine validation, backend validation, and any AEM-specific issues like dispatcher/replication config). For each real issue you can identify from the commit history or code comments, write an entry using this template:

## Issue [N]: [short title]
### Problem
### How I Investigated
### How AI Helped
### What I Validated
### Final Fix

Only include issues you can actually trace in the codebase or git log — if you can't find enough real debugging evidence, flag that clearly at the top of the file instead of inventing issues, and tell me what commits or notes you'd need me to provide.

### AI Response Summary
Found only one Git commit (`d289218`). Flagged evidence limitations at top. Reconstructed **6 runtime/build issues** from `tool-workflow.md`, `ai-prompts/debugging.md`, tests, and current code: CSRF 403 on POST (`api.ts`), list/search empty due to primary-type filter in `TicketServiceImpl`, wrong AEM port 4502 vs 6502, dashboard content node placement, HTL `TicketDashboardModel` OSGi export, Tailwind v4/PostCSS build failure. Added Mockito strictness test-harness note. Explicitly flagged **no** documented dispatcher/replication incidents and proactive (not post-incident) state-machine testing.

### Accepted
*(To be filled manually.)*

### Changed
*(To be filled manually.)*

### Rejected
*(To be filled manually.)*

### Why
*(To be filled manually.)*
