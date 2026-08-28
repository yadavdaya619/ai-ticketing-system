# Cursor Rules & Instructions

## Overview

These rules are maintained natively in `.cursor/rules/` as persistent Cursor project instructions and are consolidated here as required submission evidence for the AI Capability Exercise. Together they define how the AI assistant should approach AEM as a Cloud Service development in this repository — from project layout and module conventions through Java, HTL, dialogs, OSGi config, Vue frontend patterns, skills routing, and prompt-history logging.

## Rule Files

### aem-dialog-xml.mdc
**Applies to:** `globs: ai-practical-assessment/ui.apps/**/.content.xml`, `alwaysApply: false`

---
description: Touch UI dialog XML patterns and Granite field conventions for ui.apps
globs: ai-practical-assessment/ui.apps/**/.content.xml
alwaysApply: false
---

# Dialog XML (Touch UI)

Dialog path: `.../components/{name}/_cq_dialog/.content.xml`
Root: `sling:resourceType="cq/gui/components/authoring/dialog"` — Touch UI only (no Classic UI).

## Property names

- camelCase with `./` prefix: `name="./authorName"`
- Do **not** use reserved namespaces: `jcr:*`, `sling:*`, `cq:*`
- Names map 1:1 to `@ValueMapValue` fields

## Common Granite fields

| Need | `sling:resourceType` |
|------|----------------------|
| Text | `granite/ui/components/coral/foundation/form/textfield` |
| Textarea | `.../form/textarea` |
| Select | `.../form/select` |
| Checkbox | `.../form/checkbox` |
| Path | `.../form/pathfield` |
| Number | `.../form/numberfield` |
| Date | `.../form/datepicker` |
| RTE | `cq/gui/components/authoring/dialog/richtext` |
| Image upload | `cq/gui/components/authoring/dialog/fileupload` |

Datepicker requires both `displayedFormat` and `valueFormat` (prefer ISO for storage).

## Composite multifield

```xml
<items
    jcr:primaryType="nt:unstructured"
    sling:resourceType="granite/ui/components/coral/foundation/form/multifield"
    composite="{Boolean}true"
    fieldLabel="Items">
    <field
        jcr:primaryType="nt:unstructured"
        sling:resourceType="granite/ui/components/coral/foundation/container"
        name="./items">
        <items jcr:primaryType="nt:unstructured">
            <!-- child fields with name="./fieldName" -->
        </items>
    </field>
</items>
```

## Inheritance (resourceSuperType)

Use Sling Resource Merger: `sling:hideResource`, `sling:hideChildren`, `sling:hideProperties`, `sling:orderBefore`.

## Dialog clientlibs

Set `extraClientlibs="[ai-practical-assessment.componentname.dialog]"` on the dialog root when custom validation/UI script is needed.

---

### aem-htl-templates.mdc
**Applies to:** `globs: ai-practical-assessment/ui.apps/**/*.html`, `alwaysApply: false`

---
description: HTL template patterns, XSS contexts, and Core Image embedding for ui.apps
globs: ai-practical-assessment/ui.apps/**/*.html
alwaysApply: false
---

# HTL Templates

Resource types live under `ai-practical-assessment/components/{name}`. Models: `com.ttn.practical.assessment.models.*`.

## Structure

```html
<sly data-sly-use.model="com.ttn.practical.assessment.models.ComponentNameModel"/>
<div class="cmp-componentname" data-cmp-is="componentname"
     data-sly-test="${model.hasContent}">
    <!-- content -->
</div>
<div class="cmp-componentname cmp-componentname--empty"
     data-sly-test="${!model.hasContent && wcmmode.edit}">
    ${'Please configure this component' @ i18n}
</div>
```

- Gate output with `data-sly-test="${model.hasContent}"`
- Author empty state when `!model.hasContent && wcmmode.edit`
- Use BEM: `cmp-{name}`, `cmp-{name}__{element}`, `cmp-{name}--{modifier}`
- Hook JS with `data-cmp-is`

## XSS contexts

| Use | Expression |
|-----|------------|
| Plain text | `${model.title}` |
| Rich text | `${model.richText @ context='html'}` |
| Internal link | `${model.linkURL @ extension='html'}` |
| Attribute | `${model.alt @ context='attribute'}` |

**Never** use `@ context='unsafe'`.

## i18n

- Static labels: `${'Submit' @ i18n}`
- Author-entered dialog content: **no** `@ i18n`

## Images

Embed Core Image v3; keep CSS on a wrapper (page editor replaces the `data-sly-resource` element):

```html
<div class="cmp-card__image">
    <div data-sly-resource="${'image' @ resourceType='core/wcm/components/image/v3/image'}"></div>
</div>
```

Do not render images with raw `<img src="${properties.fileReference}">`.

---

### aem-java-sling-models.mdc
**Applies to:** `globs: ai-practical-assessment/core/**/*.java`, `alwaysApply: false`

---
description: Java and Sling Model best practices for the AEM Cloud Service core module
globs: ai-practical-assessment/core/**/*.java
alwaysApply: false
---

# Java / Sling Models

Package base: `com.ttn.practical.assessment` (`models/`, `services/`, `servlets/`, `schedulers/`, `filters/`, `listeners/`).

Every Java file must include the Apache 2.0 license header.

## Adaptable choice

```java
// Default — component properties / child resources only
@Model(adaptables = Resource.class, defaultInjectionStrategy = DefaultInjectionStrategy.OPTIONAL)

// When the model needs the request (attributes, selectors, suffix, WCM mode, i18n,
// Core Component delegation, or JSON export)
@Model(adaptables = SlingHttpServletRequest.class, defaultInjectionStrategy = DefaultInjectionStrategy.OPTIONAL)
```

Prefer `Resource` when request context is not required. Do not adapt from `SlingHttpServletRequest` unnecessarily.

## Injection and lifecycle

- Inject with `@ValueMapValue` and `@ChildResource` — never read `ValueMap` from HTL
- Process multifields in `@PostConstruct`; adapt each child to an item model
- Implement `hasContent()` (or `isEmpty()`)
- Return `Collections.unmodifiableList()` from list getters

```java
@ValueMapValue
private String title;

@ChildResource(name = "items")
private List<Resource> itemResources;

private List<ItemModel> items;

@PostConstruct
protected void init() {
    items = new ArrayList<>();
    if (itemResources != null) {
        for (Resource r : itemResources) {
            ItemModel item = r.adaptTo(ItemModel.class);
            if (item != null && item.hasContent()) {
                items.add(item);
            }
        }
    }
}
```

## Class order

1. Static fields (e.g. `RESOURCE_TYPE`)
2. Injected fields
3. Derived fields
4. `@PostConstruct`
5. Public getters / `hasContent()`
6. Private helpers

## Core Component delegation

Use `@Self @Via(type = ResourceSuperType.class)` with `SlingHttpServletRequest` as adaptable.

## Do not

- Leave `ResourceResolver` open — always close or use try-with-resources
- Use JCR `Session` directly when Sling APIs suffice
- Omit Javadoc on public classes and methods
- Hardcode UI strings in models — use HTL `@ i18n` for static labels

---

### aem-osgi-config.mdc
**Applies to:** `globs: ai-practical-assessment/ui.config/**/*.cfg.json`, `alwaysApply: false`

---
description: OSGi .cfg.json conventions and Cloud Service secrets for ui.config
globs: ai-practical-assessment/ui.config/**/*.cfg.json
alwaysApply: false
---

# OSGi Configuration (Cloud Service)

Configs live under:

```
ui.config/src/main/content/jcr_root/apps/ai-practical-assessment/osgiconfig/
├── config/           # all run-modes
├── config.author/
├── config.publish/
└── config.dev/       # local / development
```

## File naming

| Type | Pattern |
|------|---------|
| Singleton | `<PID>.cfg.json` |
| Factory | `<PID>~<name>.cfg.json` |

Example: `com.ttn.practical.assessment.services.impl.MyServiceImpl.cfg.json`

## Secrets and environment

Do **not** hardcode credentials, API keys, or tokens.

```json
{
  "apiEndpoint": "$[env:API_ENDPOINT;default=https://example.com]",
  "apiKey": "$[secret:API_KEY]"
}
```

Use `$[env:VAR_NAME]` for non-secret env vars and `$[secret:SECRET_NAME]` for secrets provisioned in Cloud Manager.

## Cloud Service rules

- Put OSGi config only in `ui.config` (not ad-hoc under `ui.apps`)
- Prefer run-mode-specific folders over environment-specific forks of code
- Keep PIDs aligned with the implementing class / component name
- Validate with the AEM analyser / Cloud Manager pipeline before relying on local-only config

---

### aem-project-conventions.mdc
**Applies to:** `alwaysApply: true`

---
description: AEM as a Cloud Service project layout, naming, and cross-file conventions for AI Practical Assessment
alwaysApply: true
---

# AEM Project Conventions

Project: **AI Practical Assessment** (`ai-practical-assessment`)
- Java package: `com.ttn.practical.assessment`
- Component group: `AI Practical Assessment`
- Apps path: `/apps/ai-practical-assessment`
- SDK: AEM as a Cloud Service (`aem-sdk-api`) — not AEM 6.5 uber-jar

## Modules

| Module | Purpose |
|--------|---------|
| `core` | OSGi bundle — Sling Models, services, servlets, schedulers |
| `ui.apps` | Components, HTL, clientlibs under `/apps` |
| `ui.apps.structure` | Immutable repository structure package |
| `ui.content` | Mutable seed content (`/content`, `/conf`, `/dam`) |
| `ui.config` | OSGi `.cfg.json` by run-mode |
| `ui.frontend` | Webpack build → clientlibs in `ui.apps` |
| `dispatcher` | Cloud Dispatcher / Apache config |
| `all` | Single deployable container package |

## Component file layout

```
ui.apps/src/main/content/jcr_root/apps/ai-practical-assessment/components/{component-name}/
├── .content.xml
├── {component-name}.html
├── _cq_dialog/.content.xml
└── _cq_editConfig.xml          # optional
```

Sling Models: `core/src/main/java/com/ttn/practical/assessment/models/`

## Naming

| Element | Convention | Example |
|---------|------------|---------|
| Component folder | kebab-case | `hero-banner` |
| HTL file | match folder | `hero-banner.html` |
| Model class | PascalCase + `Model` | `HeroBannerModel` |
| CSS (BEM) | `cmp-{name}__{element}` | `cmp-hero-banner__title` |

## Cross-file consistency

Dialog `./title` → `@ValueMapValue String title` → `${model.title}` → `.cmp-component__title`

## Do not

- Use Classic UI dialogs
- Overlay `/libs` unless required
- Put business logic in HTL — use Sling Models
- Invent project/package names — use values above

---

### aem-skills-router.mdc
**Applies to:** `alwaysApply: true`

---
description: Route prompts to the correct Adobe AEM skill under .agents/skills
alwaysApply: true
---

# AEM Skills Router

When a user prompt matches a skill below, **read that skill’s `SKILL.md` immediately** and follow its workflow exactly. Do not improvise a parallel process.

Skill root: `.agents/skills/` (workspace).

## Routing table

| Skill | Path | Use when the user asks to… |
|-------|------|----------------------------|
| `ensure-agents-md` | `.agents/skills/ensure-agents-md/SKILL.md` | Bootstrap / create `AGENTS.md` or `CLAUDE.md`, or any work when workspace root has no `AGENTS.md` on an AEM CS Maven project |
| `create-component` | `.agents/skills/create-component/SKILL.md` | Create / build / scaffold an AEM component, dialog, Sling Model, clientlibs, extend Core Components, or turn Figma into a component |
| `analyze-and-plan` | `.agents/skills/analyze-and-plan/SKILL.md` | Write acceptance criteria, requirements, definition of done, scope, or task breakdown before coding |
| `code-assessment` | `.agents/skills/code-assessment/SKILL.md` | Assess / audit / scan / modernize / fix AEM CS Java, Sling Models, OSGi, Maven quality (local, Cloud Service) |
| `prototype` | `.agents/skills/prototype/SKILL.md` | Redesign prototype, page mockup, before/after preview, visual redesign HTML, `/stardust:prototype` |

## Priority / conflicts

1. **`ensure-agents-md` first** when its gate applies (no `AGENTS.md` at workspace root + AEM CS project) — before any other skill.
2. **`create-component`** over generic “build X” when the ask is clearly an AEM component / dialog / Sling Model / Figma→component.
3. **`analyze-and-plan`** when the ask is requirements / AC / DoD **before** implementation — not when they already asked to generate the component.
4. **`code-assessment`** for AEM CS Java / Maven modernization and local quality scans.
5. **`prototype`** for visual redesign HTML prototypes (stardust) — not for creating production AEM components.

## Rules

- After selecting a skill, the **first action** is to Read its `SKILL.md` (and follow gates, e.g. `.aem-skills-config.yaml` for create-component).
- If **no** skill matches, do not invent a skill name — continue with normal project Cursor rules.
- Do **not** route to `authoring-analysis` or `code-review` via this rule.

---

### aem-vue-frontend.mdc
**Applies to:** `globs: ai-practical-assessment/ui.frontend/**/*.{vue,ts,js}`, `alwaysApply: false`

---
description: Vue 3 frontend best practices for the AEM ui.frontend module
globs: ai-practical-assessment/ui.frontend/**/*.{vue,ts,js}
alwaysApply: false
---

# Vue 3 Frontend (AEM ui.frontend)

Build path: Webpack in `ui.frontend` → `clientlib-site` / `clientlib-dependencies` under `apps/ai-practical-assessment/clientlibs`.
Categories: `ai-practical-assessment.site`, `ai-practical-assessment.dependencies`.

## AEM integration

- Keep authoring in HTL / Sling Models; use Vue for interactive islands on HTL roots
- Mount on `data-cmp-is` or a dedicated root element
- Pass authored data via `data-*` attributes or JSON from the model — do not scrape the DOM
- Do not change clientlib entry/output names that break `clientlib.config.js`

## Vue 3 conventions

- Composition API with `<script setup lang="ts">` by default
- Prefer `ref` / `computed` / `watch` over Options API
- One component per `.vue` file; PascalCase names (e.g. `HeroBanner.vue`)
- Place components under `ui.frontend/src/main/webpack/components/`
- Type props with TypeScript; no implicit `any`
- Emit typed events; never mutate props

```vue
<script setup lang="ts">
import { computed, ref } from 'vue';

const props = defineProps<{ title: string }>();
const count = ref(0);
const label = computed(() => props.title);
</script>
```

## Styling and DOM

- Align BEM with HTL: `cmp-{name}`, `cmp-{name}__{element}`, `cmp-{name}--{modifier}`
- Prefer scoped styles in SFCs; do not fight AEM editor decoration classes
- Use semantic HTML and accessibility (`aria-*`, keyboard support)

## Do not

- Replace full-page HTL with a SPA router unless explicitly required
- Put secrets or AEM admin URLs in frontend code
- Use `v-html` on untrusted/authored rich text without sanitization
- Load Vue from a CDN in production (use the Webpack clientlib bundle)

---

### ai-prompt-history.mdc
**Applies to:** `alwaysApply: true`

---
description: Classify meaningful AI-assisted development prompts and maintain prompt history under ai-prompts.
alwaysApply: true
---

# AI Prompt History Management

For every meaningful development task, first determine the primary
activity represented by the user's request.

Do not log trivial questions, greetings, or normal conversation.

## 1. Planning → ai-prompts/planning.md

Use `planning.md` when the user is asking WHAT should be built
or asking to break a requirement into tasks.

Typical indicators:
- plan
- requirements
- user stories
- scope
- acceptance criteria
- implementation steps
- task breakdown
- approach before coding

Examples:
- "Plan a support ticket system in AEM."
- "Break this requirement into development tasks."
- "What should we consider before implementing this feature?"

Log Plan-mode prompts the same way; if writes are blocked, queue the entry and append on the next Agent turn.

---

## 2. Design → ai-prompts/design.md

Use `design.md` when the user is asking HOW the solution should
be architected or structured before/during implementation.

Typical indicators:
- architecture
- design
- technical design
- system design
- component structure
- data model
- API design
- repository structure
- integration design
- scalability

Examples:
- "Design the architecture for an AEM support ticket system."
- "Where should ticket data be stored in AEM?"
- "Design the OSGi service structure."

---

## 3. Implementation → ai-prompts/implementation.md

Use `implementation.md` when the user asks to CREATE, MODIFY,
or IMPLEMENT code or configuration.

Typical indicators:
- create
- implement
- develop
- build
- add
- modify
- update
- refactor
- code
- component
- servlet
- Sling Model
- OSGi service
- dialog
- HTL
- Java
- React

Examples:
- "Create an AEM support ticket component."
- "Implement the TicketService."
- "Add a Sling Model for the ticket component."

---

## 4. Testing → ai-prompts/testing.md

Use `testing.md` when the primary task is to verify or test
existing functionality.

Typical indicators:
- test
- unit test
- integration test
- JUnit
- Mockito
- test cases
- test scenarios
- coverage
- edge cases
- validation

Examples:
- "Create JUnit tests for TicketService."
- "Add test cases for ticket creation."
- "Check the edge cases for this implementation."

---

## 5. Debugging → ai-prompts/debugging.md

Use `debugging.md` when something is broken and the user wants
to find or fix the problem.

Typical indicators:
- error
- exception
- failing
- broken
- not working
- investigate
- troubleshoot
- debug
- root cause
- stack trace

Examples:
- "Fix this OakState0001 error."
- "Why is my Sling Model returning null?"
- "Investigate this 500 error."

Log Debug-mode prompts the same way; if writes are blocked, queue the entry and append on the next Agent turn.

---

## 6. Code Review → ai-prompts/code-review.md

Use `code-review.md` when the user asks to evaluate existing
code rather than primarily implement new functionality.

Typical indicators:
- review
- code review
- best practices
- improve code quality
- security review
- performance review
- maintainability
- clean code

Examples:
- "Review this Sling Model."
- "Check this code for AEM best practices."
- "Review this implementation for security issues."

---

## 7. Documentation → ai-prompts/documentation.md

Use `documentation.md` when the primary purpose is to explain
or document an existing implementation.

Typical indicators:
- document
- documentation
- README
- explain implementation
- technical documentation
- API documentation
- deployment documentation
- setup guide

Examples:
- "Document this AEM component."
- "Create a README for this project."
- "Document the deployment process."

---

# Classification Priority

If a prompt could belong to multiple categories, select the
category representing the PRIMARY purpose of the request.

Use this priority:

1. Debugging
2. Testing
3. Implementation
4. Design
5. Planning
6. Code Review
7. Documentation

Do not create duplicate entries in multiple files unless the
user explicitly asks for it.

---

# Strong History Quality Bar

Prefer prompts and log entries that demonstrate strong AI-assisted development practice:

- **Context setting** — Include goal, constraints, stack/module (e.g. AEM CS, Vue 3, archetype module), env (ports, author/publish), and what “done” means.
- **Iteration** — Log follow-ups as new entries (or note `Follow-up to: <title>`). Do not collapse a multi-step conversation into only the final ask.
- **Review of AI output** — Always fill Accepted / Changed / Rejected / Why honestly; never treat the AI answer as automatically accepted.
- **Correction of wrong suggestions** — When the developer corrects the AI, record it under Rejected/Changed and Why.
- **Stack-specific guidance** — Record relevant stack/version/module paths in Context (AEM Cloud SDK, `ui.apps`, `core`, Dispatcher, Vue in `ui.frontend`, MCP port, etc.).
- **Testing and validation** — Prefer prompts that ask to run tests, validate behavior, or review; log evidence under Validation (commands, results, review asked).
- **Responsible context sharing** — Share what is needed (paths, versions, redacted errors); never log secrets, passwords, tokens, full credential headers, or unnecessary PII/prod dumps. Note redacted items under Context shared carefully.

---

# Prompt History Format

When logging a prompt, append an entry to the selected file.

Use:

## <Date> — <Short Title>

### Prompt
<Original prompt or accurate summary>

### AI Response Summary
<Summarize the AI's proposed solution>

### Accepted
<List what was accepted>

### Changed
<List what was changed>

### Rejected
<List what was rejected>

### Why
<Explain important changes/rejections>

Do not overwrite previous entries.

If a section has nothing to report, write:

None

---

# Weak History Anti-Patterns

Do **not**:

- Log only a one-line ask with “Accepted: everything the AI said”
- Omit Context when stack, module, or env mattered to the task
- Skip Iteration / follow-up links when the user refined the ask across turns
- Skip Rejected / Changed / Why when the user corrected the AI
- Paste the AI’s final answer as the only history (no decision fields)
- Leave Testing / Debugging / Code Review unlogged when those prompts actually happened for a feature
- Log secrets, raw Basic Auth headers, API keys, or other credentials into `ai-prompts/`

---

# Feature Coverage Checklist

For a meaningful feature arc, prompt history should ideally include at least:

1. One **Planning** or **Design** entry (what / how before or while building)
2. One **Implementation** entry (create / modify code or config)
3. One of **Testing**, **Debugging**, or **Code Review** when applicable

If a stage did not occur, do not invent it — leave that category empty for that arc.

---

# Important

The prompt history should capture the developer's decisions,
not just the AI's response.

Clearly distinguish:

- What AI proposed
- What the developer accepted
- What the developer changed
- What the developer rejected
- Why the developer made those decisions

---

## How These Rules Were Used

During development of this AEM as a Cloud Service project, these rules were applied automatically by Cursor across sessions: always-on rules (`aem-project-conventions`, `aem-skills-router`, and `ai-prompt-history`) established baseline project layout, skill routing, and prompt logging, while glob-scoped rules activated when editing files in `core`, `ui.apps`, `ui.config`, and `ui.frontend`. Component work followed the cross-file chain from Touch UI dialog properties through Sling Model injection to HTL templates with correct XSS contexts and BEM class names. Java and OSGi changes adhered to Cloud Service patterns such as optional injection, `hasContent()` guards, and `$[secret:]` placeholders instead of hardcoded credentials. The skills router directed component scaffolding and code-quality tasks to the appropriate `.agents/skills` workflows rather than ad-hoc generation, keeping outputs aligned with AEM CS best practices throughout the exercise.
