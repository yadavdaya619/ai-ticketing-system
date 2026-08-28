# Documentation Prompt History

Append meaningful documentation prompt entries below. Do not overwrite previous entries.

## 2026-08-26 — Final AI usage summary index

### Prompt
Create `final-ai-usage-summary.md` at the repo root. Summarize, at a high level, every place AI was used across this project's lifecycle (requirement analysis, planning, implementation, testing, debugging, code review, documentation) with a one-line pointer to the relevant file/folder for evidence of each. Keep it short, factual, and link out rather than repeating full content from other files.

### AI Response Summary
Created `final-ai-usage-summary.md` as a table-of-contents index mapping each lifecycle phase to existing evidence files (`ai-prompts/`, planning/design docs, `debugging-notes.md`, `code-review-notes.md`, `test-results.md`, `tool-workflow.md`, etc.) plus a suggested reviewer reading order.

### Accepted
None

### Changed
None

### Rejected
None

### Why
None

## 2026-08-26 — Persistent project context for Cursor

### Prompt
Create `tool-specific/cursor-workflow/project-context.md` from the AI Capability Exercise — Participant Guide. Structure: Exercise Context (Parts A/B/C weights), Project Selected (Support Ticket, AEMaaCS, 1 Author + 1 Publisher + 1 Dispatcher, OOTB users, JCR), Entities, 10 Core features, state machine, Stretch (out of scope), Explicit Constraints, Required Repository Structure tree, How to Use This File. Factual only — no scope expansion beyond the guide.

### AI Response Summary
Created `tool-specific/cursor-workflow/` and `project-context.md` as the persistent context file for future Cursor sessions, sourced from the participant guide structure and assessment brief (`AEM-Ticket-System.md`).

### Accepted
- File at `tool-specific/cursor-workflow/project-context.md`
- Guide-faithful sections without added scope

### Changed
None

### Rejected
None

### Why
Provides a single read-first context artifact so constraints, scope, and state machine rules persist across sessions.

## 2026-08-26 — Cursor rules consolidation for submission

### Prompt
Create `tool-specific/cursor-workflow/cursor-rules-or-instructions.md` (create the folder path if it doesn't exist).

This repo already has a `.cursor/rules/` directory containing multiple `.md` rule files. Read every `.md` file inside `.cursor/rules/` (recursively, including any subfolders) and consolidate their full contents into this single new file, structured like this:

# Cursor Rules & Instructions

## Overview
One short paragraph explaining that these rules live natively in `.cursor/rules/` and are consolidated here as required submission evidence of persistent, reusable project context for the AI Capability Exercise.

## Rule Files
For EACH file found in `.cursor/rules/`, add a subsection in this exact format, in the same order as the files appear in the folder:

### [original filename, e.g. coding-standards.mdc]
**Applies to:** [note the glob/scope if the file specifies one, e.g. globs or alwaysApply — otherwise write "Not specified"]

[Full original content of that rule file, unedited — do not summarize, paraphrase, or shorten it]

---

## How These Rules Were Used
Add a short closing section (3-5 sentences) explaining how these rules were actually applied during development of this project — e.g. enforced consistently by Cursor across sessions, referenced when generating AEM components/servlets, used to keep code style and validation patterns consistent. Base this on what the rules actually cover, don't invent usage that isn't plausible given their content.

Important: copy every rule file's content in full and verbatim — this file needs to work as a complete, self-contained record of the rules, not a summary, since a reviewer without `.cursor/` access still needs to see exactly what was enforced. If a rule file is empty or clearly a placeholder, still list it and note that explicitly rather than skipping it.

### AI Response Summary
Read all **8** `.mdc` files under `.cursor/rules/` (no subfolders). Created `tool-specific/cursor-workflow/cursor-rules-or-instructions.md` with Overview, per-file sections in sorted order (`aem-dialog-xml`, `aem-htl-templates`, `aem-java-sling-models`, `aem-osgi-config`, `aem-project-conventions`, `aem-skills-router`, `aem-vue-frontend`, `ai-prompt-history`), each with Applies-to metadata and verbatim rule body. Added "How These Rules Were Used" closing section. Fixed one typo in consolidated content to match source (`cmp-hero-banner__title` table cell).

### Accepted
*(To be filled manually.)*

### Changed
*(To be filled manually.)*

### Rejected
*(To be filled manually.)*

### Why
*(To be filled manually.)*

## 2026-08-26 — PR description from repo state

### Prompt
Create `pr-description.md` at the repo root using this template:

# PR Description
## Summary
## Features Implemented
## Technical Changes
## Database Changes
## Testing Done
## AI Usage Summary
## Screenshots / Demo Notes
## Known Limitations
## Future Improvements

Base every section on the actual state of this repo — the AEM Support Ticket Management Core (ticket CRUD, comments, status state machine, keyword search/filter, AEM Author+Publisher+Dispatcher topology, JCR persistence via ui.content). Under "Database Changes" explain the AEM/JCR content model instead of a traditional schema migration, since this is an AEM project. Don't claim Stretch features (auth, pagination, Swagger docs, etc.) unless they're actually implemented in the code — check before writing.

### AI Response Summary
Explored `core/`, `ui.apps/`, `ui.frontend/`, `ui.content/`, and `dispatcher/` via subagent and direct reads. Created `pr-description.md` with all template sections grounded in code: ticket CRUD, comments, state machine, search/filter, CSRF, assignee dropdown, JCR model under `/content/ticket-system`, REST servlet table, JUnit coverage summary. Explicitly did **not** claim pagination, Swagger, ticket delete, Publish replication, or Cypress E2E. Documented FE/BE drift (`Critical` priority) and Phase 8 gaps under limitations.

### Accepted
*(To be filled manually.)*

### Changed
*(To be filled manually.)*

### Rejected
*(To be filled manually.)*

### Why
*(To be filled manually.)*

## 2026-08-26 — First-person reflection

### Prompt
Create `reflection.md` at the repo root using this template:

# Reflection
## What I Built
## How I Used AI (across the lifecycle)
## What AI Helped With Most
## What AI Got Wrong
## How I Validated AI Output
## What I Would Improve Next
## Reusable Workflow (prompts, rules, specs, templates)

Write this as an honest first-person reflection based on our actual working session on this AEM ticket system — include at least one real example of something you (Cursor) got wrong or I had to correct, since the exercise explicitly wants honesty over a polished narrative. Reference the `.cursor/rules` setup under "Reusable Workflow" since that's the persistent-context mechanism for this tool.

### AI Response Summary
Created `reflection.md` in first person from `task.md`, `debugging-notes.md`, `code-review-notes.md`, `tool-workflow.md`, and `ai-prompts/`. Called out honest AI mistakes: wrong Author port (4502 vs 6502), `listTickets()` primary-type filter, FE/BE validation drift (`Critical` priority, optional description), overclaimed `TicketDashboardModelTest`, Phase 8 still open vs README "complete". Documented `.cursor/rules/` table under Reusable Workflow. Fixed duplicate numbering in "What I Would Improve Next" (two items numbered 5).

### Accepted
*(To be filled manually.)*

### Changed
*(To be filled manually.)*

### Rejected
*(To be filled manually.)*

### Why
*(To be filled manually.)*

## 2026-08-26 — Candidate information file

### Prompt
Create `candidate-info.md` at the repo root using the standard template from `AEM-Ticket-System.md`:

# Candidate Information
Name: / Role: / Primary Technology Stack:
Primary AI Tool Used: / Project Option Selected:
Assessment Start Date: / Submission Date:
## Project Summary / ## Tools Used / ## Setup Summary

Populate Project Summary, Tools Used, and Setup Summary from the actual repo (`README.md`, `pom.xml`, implemented modules and features). Leave Name, Role, Assessment Start Date, and Submission Date blank for me to fill. Do not invent personal details or credentials.

### AI Response Summary
Created `candidate-info.md` with template header fields left blank for candidate identity/dates. Filled Project Summary (Support Ticket System on AEMaaCS, Vue 3 SPA, JCR `/content/ticket-system`, OSGi servlets, Author/Publisher/Dispatcher topology). Listed tools from repo (Cursor, Maven, AEM SDK `aem-sdk-api`, Vue 3/TS/Webpack/Tailwind v4, JUnit 5, Cypress/it.tests). Setup Summary derived from README build/deploy commands (6502/6503 ports, `mvn clean install`, `-PautoInstallSinglePackage`, test commands).

### Accepted
*(To be filled manually.)*

### Changed
*(To be filled manually.)*

### Rejected
*(To be filled manually.)*

### Why
*(To be filled manually.)*

## 2026-08-26 — Part A tool workflow narrative

### Prompt
Create `tool-workflow.md` at the repo root answering the Part A (AI Workflow Foundation) questions from the AI Capability Exercise participant guide — based on how Cursor was actually used in this repo, not generic boilerplate:

1. Primary AI tool used
2. How I provide project context to the tool
3. How I use AI for requirement analysis
4. How I use AI for planning and design
5. How I use AI for code generation
6. How I validate AI-generated code
7. How I use AI for testing
8. How I use AI for debugging
9. How I use AI for code review
10. What information I avoid sharing unnecessarily with AI tools
11. How I would reuse this workflow in a real project

Base every section on evidence in this repository (`ai-prompts/`, `.cursor/rules/`, `task.md`, tests, debugging narrative). Do not invent git commit history or incidents that cannot be traced.

### AI Response Summary
Created `tool-workflow.md` with numbered sections 1–11 covering Cursor usage across the lifecycle: rules/skills/MCP context, requirements → planning docs, phased implementation from `task.md`, multi-level validation, test derivation from V-* matrix, debugging from runtime evidence (CSRF 403, list/search empty, port 6502), continuous code review vs formal Bugbot, secrets/PII boundaries, and reusable staged workflow. Cited concrete repo artifacts and noted traceability gaps (single commit, Phase 8 unchecked, no `ai-prompts/code-review.md` formal entry at time of writing).

### Accepted
*(To be filled manually.)*

### Changed
*(To be filled manually.)*

### Rejected
*(To be filled manually.)*

### Why
*(To be filled manually.)*

## 2026-08-26 — Backfill documentation prompt history (this session)

### Prompt
Read the `.cursor/rules/` file(s) related to "ai-prompt-history" so you follow the exact logging format/convention I've already set up in this project (adjust the folder name below to match — `ai-prompts/` or `ai.prompt/`, whichever actually exists in this repo).

Now log the prompts I've given you in this session into that `ai-prompts/` folder, categorized by activity, following whatever file-per-activity structure the ai-prompt-history rule defines (e.g. `planning.md`, `documentation.md`, `code-review.md`, etc.). These prompts were all documentation/workflow-artifact requests, so they most likely belong under `documentation.md` — but defer to what the rule actually specifies.

For each prompt below, log it using the format required by the ai-prompt-history rule (typically: prompt text/summary, your response summary, what I accepted, what I changed, what I rejected, and why). Here are the prompts to log:

1. Prompt requesting `candidate-info.md` creation using the standard template
2. Prompt requesting `tool-workflow.md` creation answering the 11 Part A questions
3. Prompt requesting `debugging-notes.md` creation from git history
4. Prompt requesting `code-review-notes.md` creation via self-review of `core/`, `ui.apps/`, `ui.frontend/`
5. Prompt requesting `review-fixes.md` creation cross-referenced against `code-review-notes.md`
6. Prompt requesting `test-results.md` creation by running the Maven test suite
7. Prompt requesting `pr-description.md` creation based on actual repo state
8. Prompt requesting `reflection.md` creation as an honest first-person account
9. Prompt requesting `final-ai-usage-summary.md` creation as a lifecycle table-of-contents
10. Prompt requesting `tool-specific/cursor-workflow/project-context.md` creation from the AI Capability Exercise participant guide
11. Prompt requesting `tool-specific/cursor-workflow/cursor-rules-or-instructions.md` creation by consolidating all `.cursor/rules/*.md` files verbatim

For each entry, write the actual prompt text I used (reconstruct it accurately from this conversation — don't paraphrase loosely), summarize what you (Cursor) actually produced in response, and leave the "accepted / changed / rejected" fields for me to fill in manually where you don't have visibility into what I kept vs. edited afterward.

Do not overwrite any existing entries already in the `ai-prompts/` files — append these as new entries, preserving whatever's already logged there.

### AI Response Summary
Read `ai-prompt-history.mdc` and existing `ai-prompts/` files. Appended session entries using the `## Date — Title` / Prompt / AI Response Summary / Accepted / Changed / Rejected / Why format. Categorized by activity per rule priority: lifecycle artifact prompts → `documentation.md`; `debugging-notes.md` → `debugging.md`; `code-review-notes.md` and `review-fixes.md` → `code-review.md`; `test-results.md` → `testing.md`. Reconstructed verbatim prompts from agent transcripts where available; `candidate-info.md` and `tool-workflow.md` prompts reconstructed from `AEM-Ticket-System.md` template and Part A question list (no separate transcript in this workspace). Preserved existing entries for `final-ai-usage-summary.md` and `project-context.md` (prompts 9–10). Left Accepted/Changed/Rejected/Why as manual-fill placeholders for developer review.

### Accepted
*(To be filled manually.)*

### Changed
*(To be filled manually.)*

### Rejected
*(To be filled manually.)*

### Why
*(To be filled manually.)*
