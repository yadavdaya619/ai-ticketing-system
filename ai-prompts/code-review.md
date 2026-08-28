# Code Review Prompt History

Append meaningful code-review prompt entries below. Do not overwrite previous entries.

## 2026-08-26 — Review fixes document

### Prompt
Create `review-fixes.md` at the repo root. Cross-reference `code-review-notes.md` (create it first if it doesn't exist yet) against the actual current state of the code, and list each fix as:

## Fix [N]
Issue:
File(s) changed:
What changed:
Why:

Base this only on real changes reflected in the git history or current code — don't fabricate fixes that aren't actually in the repo.

### AI Response Summary
`code-review-notes.md` already existed. Cross-checked against commit `d289218` and current sources. Created `review-fixes.md` with **7 verified fixes**: CSRF in `api.ts`, list primary-type removal in `TicketServiceImpl`, regression tests in `TicketServiceImplTest`, dashboard content placement in `ticket-system/.content.xml`, BND model export in `pom.xml`, Mockito LENIENT on `TicketValidatorTest`, port-6502 process correction. Listed open review items (Critical priority drift, etc.) separately as not fixed.

### Accepted
*(To be filled manually.)*

### Changed
*(To be filled manually.)*

### Rejected
*(To be filled manually.)*

### Why
*(To be filled manually.)*

## 2026-08-26 — Self-review of core, ui.apps, ui.frontend

### Prompt
Create `code-review-notes.md` at the repo root using this template:

# Code Review Notes
## AI-Assisted Review Summary
## My Review Observations
## Changes Made After Review
## Suggestions Rejected (and why)

Do a self-review pass over the `core/`, `ui.apps/`, and `ui.frontend/` modules in this repo right now — flag anything that looks like it needs cleanup (naming, error handling, validation gaps, hardcoded values), note what you'd fix vs. what's acceptable as-is, and explain any AI suggestion during our session that I pushed back on or you had to correct. Be specific with file paths and line references.

### AI Response Summary
Ran parallel subagent reviews of `core/` and `ui.apps`/`ui.frontend`, then verified findings against source. Created `code-review-notes.md` with AI-assisted summary, prioritized observations (FE `Critical` priority vs backend Low/Medium/High; optional description vs V-C2/V-U2; silent `TicketUserServiceImpl` errors; `mapApiError` drift; missing servlet tests; absent `TicketDashboardModelTest`), acceptable-as-is items (CSRF, thin model, state machine), changes made during development (not this session), and rejected suggestions from `tool-workflow.md` / `ai-prompts/` history.

### Accepted
*(To be filled manually.)*

### Changed
*(To be filled manually.)*

### Rejected
*(To be filled manually.)*

### Why
*(To be filled manually.)*
