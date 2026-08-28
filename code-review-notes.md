# Code Review Notes

# Code Review Notes

Self-review of `core/`, `ui.apps/`, and `ui.frontend/` performed on 2026-08-28. The codebase progression is tracked across recent commits including `d4de3a1` ("commiting till phase 3"), `82c0435` ("code committed till project working"), `7c7ec14` ("phase 8 and 9 completed"), and the final commit `c5eb986` ("last commit to save all the file changes"); findings below reflect the static review of current sources at HEAD (`c5eb986`), cross-checked against `acceptance-criteria.md`, `api-contract.md`, and `tool-workflow.md`.

---

## AI-Assisted Review Summary

Cursor (Agent mode) reviewed all `ticketsystem` Java sources, servlet layer, Vue SPA under `site/ticket/`, and the `ticket-dashboard` HTL component. The review focused on:

- FE/BE alignment for the V-* validation matrix
- Error handling and API contract consistency
- Hardcoded values and AEM conventions (BEM, thin Sling Model, CSRF)
- Test coverage gaps vs claims in `acceptance-criteria.md`

**Overall assessment:** The architecture is sound for an assessment project — thin HTL mount, OSGi services own domain logic, backend validation is authoritative, state machine is well-tested. The main gaps are **frontend/backend drift** (Critical priority, description required, error message text), **silent failure paths** in user lookup, **missing servlet/service tests**, and **minor security hardening** on `ticketId` path segments. None of these block local demo use; several would be blockers before production.

| Severity | Count | Examples |
|----------|-------|----------|
| High | 3 | FE `Critical` priority vs BE; blank description allowed on FE; `TicketUserServiceImpl` swallows errors |
| Medium | 6 | Auth error message drift; 405 response shape; no servlet tests; `ticketId` not validated |
| Low | 8 | Duplicated `STATUS_BADGE`; BEM wrapper missing; tab ARIA; `NT_UNSTRUCTURED` unused |

---

## My Review Observations

### High priority — fix before calling validation “shared”

#### 1. Frontend allows `Critical` priority; backend rejects it

**Backend** allows only Low / Medium / High:

```130:137:core/src/main/java/com/ttn/practical/assessment/core/ticketsystem/constants/TicketConstants.java
    public static final String PRIORITY_LOW    = "Low";
    public static final String PRIORITY_MEDIUM = "Medium";
    public static final String PRIORITY_HIGH   = "High";

    /** Ordered list of all priority values (useful for validation). */
    public static final String[] ALL_PRIORITIES = {
        PRIORITY_LOW, PRIORITY_MEDIUM, PRIORITY_HIGH
    };
```

**Frontend** exposes and validates `Critical`:

```1:3:ui.frontend/src/main/webpack/site/ticket/types.ts
export type Priority = 'Low' | 'Medium' | 'High' | 'Critical';

export const PRIORITIES: Priority[] = ['Low', 'Medium', 'High', 'Critical'];
```

```24:27:ui.frontend/src/main/webpack/site/ticket/validation.ts
function priorityRules(priority?: string): string | null {
  if (!priority)                       return 'Priority is required.';
  if (!PRIORITIES.includes(priority as any)) return 'Priority must be Low, Medium, High, or Critical.';
  return null;
```

`CreateTab.vue` L132 and `DetailTab.vue` L282 render all `PRIORITIES` in `<select>`. User can submit Critical; API returns `"Priority must be Low, Medium, or High."` (`TicketValidator.java` L147).

**Verdict:** Needs cleanup — remove `Critical` from FE or add to BE + docs.

---

#### 2. Description required on backend; optional on frontend

**Backend** (`TicketValidator.java` L136–137):

```java
if (isBlank(description)) {
    errors.put("description", "Description is required.");
}
```

**Frontend** (`validation.ts` L19–22) — only max-length, no required check:

```typescript
function descRules(desc?: string): string | null {
  if ((desc?.length ?? 0) > 4000) return 'Description must be 4000 characters or fewer.';
  return null;
}
```

**Create flow** sends empty description as omitted field (`CreateTab.vue` L48):

```typescript
description: form.description || undefined,
```

UI label has no required marker (`CreateTab.vue` L104). Same gap on update (`DetailTab.vue` L107).

**Verdict:** Needs cleanup — add required check to `descRules` and mark field required in UI. `acceptance-criteria.md` claims V-C2/V-U2 are covered; `TicketValidatorTest` has V-C8/V-U8 (length) but **no V-C2/V-U2 blank-description tests**.

---

#### 3. `TicketUserServiceImpl` fails silently

On `UserManager == null` or `RepositoryException`, the service returns an empty list with at most a log line:

```28:47:core/src/main/java/com/ttn/practical/assessment/core/ticketsystem/service/impl/TicketUserServiceImpl.java
    public List<UserDto> getGroupMembers(ResourceResolver resolver) {
        UserManager um = resolver.adaptTo(UserManager.class);
        if (um == null) return Collections.emptyList();
        try {
            ...
        } catch (RepositoryException e) {
            LOG.error("Failed to read group members for {}", TicketConstants.USER_GROUP_ID, e);
            return Collections.emptyList();
        }
    }
```

`isGroupMember` (L51–54) calls `getGroupMembers` and streams — so a JCR failure makes **every** assignee check fail and can cause false 403s via `requireGroupMember`.

**Frontend** also hides user-load failure (`App.vue` L35–36):

```typescript
try { users.value = (await api.listUsers()).items; } catch { /* non-critical */ }
```

Assignee dropdown is empty with no banner.

**Verdict:** Needs cleanup — propagate or surface errors; at minimum log + UI feedback on `listUsers` failure.

---

### Medium priority

#### 4. Error message drift (FE remaps API messages)

| Scenario | Backend | Frontend |
|----------|---------|----------|
| Unauthorized | `TicketException.java` L28: `"You must be signed in to continue."` | `validation.ts` L69: `"You must be logged in to perform this action."`; `ListTab.vue` L56: `"You must be logged in."` |
| Forbidden | `TicketException.java` L34: `"You do not have permission to manage tickets."` | `validation.ts` L70; `ListTab.vue` L57: `"You don't have permission to view tickets."` |
| Not found | `TicketException.java` L40: `"Ticket was not found."` | `validation.ts` L71: `"Ticket not found."`; `DetailTab.vue` L85 uses raw `err?.message` |
| Assignee invalid | `TicketValidator.java` L154–155 | `validation.ts` L32 |
| Comment required | `TicketValidator.java` L104: `"Comment message is required."` | `validation.ts` L54: `"Comment is required."` |

`mapApiError` overrides server text for auth/not-found codes, so the documented V-* messages in `task.md` are never shown for those cases on the FE.

**Verdict:** Acceptable for UX polish if documented; needs cleanup if “shared FE/BE messages” is a hard requirement — either use `e.message` directly or centralize one copy in a shared constants module.

---

#### 5. 405 and malformed JSON responses break `ErrorDto` contract

**405** uses ad-hoc `Map.of` instead of `ErrorDto` / `writeError`:

```99:101:core/src/main/java/com/ttn/practical/assessment/core/ticketsystem/servlets/TicketServlet.java
            resp.setStatus(SlingHttpServletResponse.SC_METHOD_NOT_ALLOWED);
            resp.setContentType(CONTENT_JSON);
            MAPPER.writeValue(resp.getWriter(), Map.of("code", "METHOD_NOT_ALLOWED", "message", "Method not allowed."));
```

**Invalid JSON** uses undocumented `_body` field key (`AbstractTicketServlet.java` L47–48); not in `api-contract.md`, not mapped in `mapApiError`.

**Verdict:** Needs cleanup for API consistency.

---

#### 6. No `ticketId` format / path validation

`ticketIdFromSuffix` (`AbstractTicketServlet.java` L74–79) passes the raw suffix segment to services. `requireTicket` concatenates without sanitization (`TicketServiceImpl.java` L188–189):

```java
Resource ticket = resolver.getResource(TicketConstants.ROOT_PATH + "/" + ticketId);
```

UUIDs are generated at create (L68), but GET/PUT/POST handlers accept any string. Low practical risk on Author with auth, but worth a UUID regex or reject `..` segments.

**Verdict:** Harden before production; acceptable as-is for local assessment.

---

#### 7. Test coverage gaps

| Claimed (`acceptance-criteria.md`) | Actual |
|-----------------------------------|--------|
| `TicketDashboardModelTest` — 4 tests (L101) | **File not present** in repo |
| V-C2 blank description | Validator enforces; **no test** in `TicketValidatorTest` |
| Servlet routing / auth | No `*Servlet*Test` |
| `TicketServiceImpl` CRUD | Only 3 list/search tests (`TicketServiceImplTest.java`) |
| `TicketUserServiceImpl` | No tests |

State machine (`TicketStateMachineServiceImplTest`) and validator (`TicketValidatorTest`, 36 cases) are strong.

**Verdict:** Needs cleanup — add missing tests or correct acceptance docs.

---

#### 8. `CreateTab.vue` ref unwrapping

```15:20:ui.frontend/src/main/webpack/site/ticket/CreateTab.vue
const form: Partial<Ticket> = ref({
  title:       '',
  description: '',
  priority:    undefined,
  assignedTo:  null,
}).value;
```

Immediately unwrapping `.value` defeats the ref; `DetailTab.vue` L22 correctly uses `const form = ref<Partial<Ticket>>({})`. v-model still mutates the plain object, but this is inconsistent and fragile.

**Verdict:** Needs cleanup — use `const form = ref({...})` like DetailTab.

---

### Low priority / polish

| Item | Location | Verdict |
|------|----------|---------|
| `NT_UNSTRUCTURED` defined but never set on create | `TicketConstants.java` L48; `TicketServiceImpl.java` L72–84 | Low — listing no longer depends on primary type (post-debug fix) |
| Profile property paths hardcoded | `TicketUserServiceImpl.java` L62–63, L72–75, L82–84 | Acceptable; could move to constants |
| `isGroupMember` O(n) full group scan | `TicketUserServiceImpl.java` L51–54 | Acceptable at assessment scale |
| Duplicated `STATUS_BADGE` map | `ListTab.vue` L26–32; `DetailTab.vue` L45–51 | Extract shared module |
| Length limits duplicated (120/4000/2000) | `validation.ts` L15, L20, L55 vs `TicketConstants` | Acceptable; single FE constants file would help |
| `main.ts` hardcoded API fallback | `main.ts` L19 | Acceptable safety net; masks missing Sling Model |
| No `cmp-ticket-dashboard` BEM root | `ticket-dashboard.html` L10–12 | Acceptable for SPA island; convention gap vs `helloworld` |
| Tab strip missing ARIA tab pattern | `App.vue` L81–94 | Needs cleanup for a11y claims in `acceptance-criteria.md` |
| List filter inputs lack labels | `ListTab.vue` L79–94 | Needs cleanup |
| `changeStatus` no loading guard | `DetailTab.vue` L123–130 | Minor UX — double-submit possible |
| `TicketValidator` as concrete OSGi service | `TicketValidator.java` L29–30 | Acceptable for assessment |

---

### Acceptable as-is (no action required for assessment scope)

- **Architecture:** Thin `TicketDashboardModel` (`TicketDashboardModel.java` L13–22); HTL mount with `data-api-base` from model (`ticket-dashboard.html` L9–13); business logic in services, not HTL.
- **CSRF handling:** `api.ts` L3–25 fetches Granite token for mutating requests — correct AEM pattern.
- **State machine:** `TicketStateMachineServiceImpl` with named invalid-pair messages (V-S3–V-S8) and 20 tests — well done.
- **Auth in servlets:** `checkAuth` on every route (`AbstractTicketServlet.java` L36–38).
- **Server-field rejection:** V-C6/V-U6 `_server` key (`TicketValidator.java` L55–57, L79–81).
- **List/search fix:** Property-based ticket detection, not primary type (`TicketServiceImpl.java` L45–47).
- **Field-level a11y on forms:** `FieldError.vue`, `aria-invalid` / `aria-describedby` on create/edit inputs.
- **No component dialog:** Zero authorable properties on `ticket-dashboard` — dialog not needed.
- **No hardcoded production credentials** in executable source (per `acceptance-criteria.md` § Security).

---

## Changes Made After Review

These changes were made **during development** (documented in `tool-workflow.md` / `debugging-notes.md`), not as a result of this 2026-08-26 review pass. No code was modified during this review session.

| Change | Module | Evidence |
|--------|--------|----------|
| Added CSRF token to mutating API calls | `ui.frontend/.../api.ts` L3–25 | Fixed 403 before servlet entry |
| Removed primary-type gate in `listTickets` | `core/.../TicketServiceImpl.java` L45–47 | List/search returned empty while detail worked |
| Regression tests for list independent of node type | `core/.../TicketServiceImplTest.java` L52–58 | `listsTicketWithoutDependingOnPrimaryNodeType` |
| Placed dashboard component at `root/container/container` | `ui.content/.../ticket-system/.content.xml` L18–32 | Page rendered without Vue mount |
| Exported Sling Model package from core bundle | Root `pom.xml` BND L173–182 | HTL could not adapt `TicketDashboardModel` |
| `@MockitoSettings(strictness = LENIENT)` on validator tests | `TicketValidatorTest.java` L33–34 | Unused stubbing under strict Mockito |
| Corrected AEM Author port to 6502 (process, not code) | `ai-prompts/debugging.md` | Wrong Quickstart on 4502 |

**Recommended follow-ups from this review (not yet implemented):**

1. Remove `Critical` from `types.ts` / `PRIORITIES` / `priorityRules` message.
2. Add description required to `descRules` + UI markers; add V-C2/V-U2 JUnit tests.
3. Align `mapApiError` strings with backend or display `e.message` for all codes.
4. Add `TicketDashboardModelTest` or remove claim from `acceptance-criteria.md`.
5. Extract shared `STATUS_BADGE`; fix `CreateTab` ref pattern; add tab ARIA roles.

---

## Suggestions Rejected (and why)

From project `ai-prompts/` history and `tool-workflow.md` — not from pushback in the current chat session (this session only requested the review document).

| AI suggestion | Outcome | Why |
|---------------|---------|-----|
| Route to `authoring-analysis` and `code-review` skills via AEM skills router | **Rejected** (removed from router) | User narrowed router to five skills; formal authoring-analysis and code-review auto-routing were out of scope (`ai-prompts/implementation.md` L110–111). |
| Use AEM Author port `4502` by default | **Rejected / corrected** | Wrong local instance; MCP and project POM target Cloud Service Author on **6502** (`ai-prompts/debugging.md`, `ai-prompts/implementation.md` L18). |
| Initial `appId` `ai-assessment` in archetype generate | **Changed** | User corrected to `ai-practical-assessment` to match project naming (`ai-prompts/implementation.md` L47). |
| Broad refactors or unnecessary code during phase execution | **Rejected** | `tool-workflow.md` L116 — kept changes minimal and phase-scoped. |
| Vue Router for ticket tabs | **Rejected** (design lock) | Requirements specify single AEM page with SPA tabs, no Vue Router (`ai-prompts/planning.md` L38, `design-notes.md`). |
| Business logic in Sling Models | **Rejected** (design lock) | Thin models for mount config only; domain logic in OSGi services (`design-notes.md`, `requirements-analysis.md`). |
| Formal Bugbot / dedicated PR review pass | **Not run** | Continuous cross-check against V-* matrix instead; `ai-prompts/code-review.md` has no entries (`tool-workflow.md` L119). |

**During this review session:** No AI-generated fix suggestions were proposed to the user for acceptance/rejection — this pass produced documentation only.
