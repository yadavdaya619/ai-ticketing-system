# Final AI Usage Summary

High-level index of where **Cursor** was used across the Support Ticket Management System lifecycle. Follow the links for evidence; this file does not duplicate those artifacts.

**Primary tool:** Cursor (chat/Composer, Agent, Plan, Ask, Debug) — see [`tool-workflow.md`](./tool-workflow.md) and [`candidate-info.md`](./candidate-info.md).

---

## Requirement analysis

| Activity | Evidence |
|----------|----------|
| Original assessment brief | [`AEM-Ticket-System.md`](./AEM-Ticket-System.md) |
| AI-assisted requirements extraction and scope decisions | [`requirements-analysis.md`](./requirements-analysis.md) |
| Consolidated functional spec (entities, state machine, stack) | [`spec.md`](./spec.md) |
| Workflow narrative (§3) | [`tool-workflow.md`](./tool-workflow.md) §3 |
| Prompt log | [`ai-prompts/planning.md`](./ai-prompts/planning.md) — entry *2026-08-24 — Support Ticket planning docs* |

---

## Planning

| Activity | Evidence |
|----------|----------|
| Phased implementation checklist (Phases 1–10) | [`task.md`](./task.md) |
| Milestones, risks, AI usage plan | [`implementation-plan.md`](./implementation-plan.md) |
| Acceptance IDs and V-* validation matrix | [`acceptance-criteria.md`](./acceptance-criteria.md) |
| Test scope before implementation | [`test-strategy.md`](./test-strategy.md) |
| Prompt log (planning docs + prompt-history rule) | [`ai-prompts/planning.md`](./ai-prompts/planning.md) |
| Workflow narrative (§4) | [`tool-workflow.md`](./tool-workflow.md) §4 |

---

## Design

| Activity | Evidence |
|----------|----------|
| Architecture (HTL → Vue → servlets → OSGi → JCR) and state-machine diagram | [`design-notes.md`](./design-notes.md) |
| JCR structure and least-privilege ACLs | [`data-model.md`](./data-model.md) |
| REST endpoints and error contract | [`api-contract.md`](./api-contract.md) |
| Single-page SPA tab flow | [`ui-flow.md`](./ui-flow.md) |
| Lifecycle reflection on design decisions | [`reflection.md`](./reflection.md) — *How I Used AI* |
| Prompt log | [`ai-prompts/design.md`](./ai-prompts/design.md) — scaffold only; design captured in root docs above |

---

## Implementation

| Activity | Evidence |
|----------|----------|
| Phase-by-phase code generation (backend, HTL, Vue, Tailwind, ACLs) | [`task.md`](./task.md) (checked items); modules [`core/`](./core/), [`ui.apps/`](./ui.apps/), [`ui.frontend/`](./ui.frontend/), [`ui.content/`](./ui.content/) |
| Prompt log (archetype, MCP config, Cursor rules, PR description) | [`ai-prompts/implementation.md`](./ai-prompts/implementation.md) |
| Workflow narrative (§5) | [`tool-workflow.md`](./tool-workflow.md) §5 |
| Cursor rules and AEM skill routing used during generation | [`.cursor/rules/`](./.cursor/rules/), [`.agents/skills/`](./.agents/skills/) |
| Local AEM MCP integration | [`.cursor/mcp.json`](./.cursor/mcp.json) |

---

## Testing

| Activity | Evidence |
|----------|----------|
| Test strategy and V-* / state-machine coverage plan | [`test-strategy.md`](./test-strategy.md) |
| JUnit 5 unit tests | [`core/src/test/java/`](./core/src/test/java/) (`ticketsystem/`) |
| Maven test run output and pass/fail summary | [`test-results.md`](./test-results.md) |
| Acceptance cross-check (backend, frontend, tests) | [`acceptance-criteria.md`](./acceptance-criteria.md) |
| Prompt log | [`ai-prompts/testing.md`](./ai-prompts/testing.md) |
| Workflow narrative (§7) | [`tool-workflow.md`](./tool-workflow.md) §7 |

---

## Debugging

| Activity | Evidence |
|----------|----------|
| Runtime incident write-ups (CSRF 403, empty list/search, dashboard mount, model export) | [`debugging-notes.md`](./debugging-notes.md) |
| Verified fixes mapped to source changes | [`review-fixes.md`](./review-fixes.md) |
| AEM port / MCP instance correction | [`ai-prompts/debugging.md`](./ai-prompts/debugging.md) |
| Workflow narrative (§8) | [`tool-workflow.md`](./tool-workflow.md) §8 |

---

## Code review

| Activity | Evidence |
|----------|----------|
| Static self-review (FE/BE drift, tests, security) | [`code-review-notes.md`](./code-review-notes.md) |
| Fixes applied after review vs open findings | [`review-fixes.md`](./review-fixes.md) |
| Prompt log | [`ai-prompts/code-review.md`](./ai-prompts/code-review.md) |
| Workflow narrative (§9) | [`tool-workflow.md`](./tool-workflow.md) §9 |

---

## Documentation

| Activity | Evidence |
|----------|----------|
| Project README and doc index | [`README.md`](./README.md) |
| Candidate submission summary | [`candidate-info.md`](./candidate-info.md) |
| PR-style delivery summary | [`pr-description.md`](./pr-description.md) |
| End-of-project reflection on AI use | [`reflection.md`](./reflection.md) |
| End-to-end AI workflow write-up (Part A) | [`tool-workflow.md`](./tool-workflow.md) |
| Prompt log | [`ai-prompts/documentation.md`](./ai-prompts/documentation.md) |

---

## Prompt history (all categories)

Structured decision log (accepted / changed / rejected) maintained per [`.cursor/rules/ai-prompt-history.mdc`](./.cursor/rules/ai-prompt-history.mdc):

| Category | File |
|----------|------|
| Planning | [`ai-prompts/planning.md`](./ai-prompts/planning.md) |
| Design | [`ai-prompts/design.md`](./ai-prompts/design.md) |
| Implementation | [`ai-prompts/implementation.md`](./ai-prompts/implementation.md) |
| Testing | [`ai-prompts/testing.md`](./ai-prompts/testing.md) |
| Debugging | [`ai-prompts/debugging.md`](./ai-prompts/debugging.md) |
| Code review | [`ai-prompts/code-review.md`](./ai-prompts/code-review.md) |
| Documentation | [`ai-prompts/documentation.md`](./ai-prompts/documentation.md) |

---

## Suggested reviewer path

1. [`tool-workflow.md`](./tool-workflow.md) — how Cursor was used end to end  
2. [`ai-prompts/`](./ai-prompts/) — dated prompts and developer decisions  
3. [`task.md`](./task.md) + [`acceptance-criteria.md`](./acceptance-criteria.md) — planned vs delivered  
4. [`debugging-notes.md`](./debugging-notes.md) + [`code-review-notes.md`](./code-review-notes.md) — issues found and review findings  
5. [`test-results.md`](./test-results.md) — executed test evidence  
6. [`reflection.md`](./reflection.md) — what worked, what AI got wrong, lessons learned
