# Design Notes — Support Ticket System

## Architecture Overview (frontend, backend, database)

```mermaid
flowchart TB
  subgraph aemPage [AEM_Dashboard_Page]
    HTL[HTL_plus_thin_SlingModel]
    Vue[Vue3_SPA_tabs]
    HTL -->|"data-cmp-is data-api-base"| Vue
  end
  subgraph tabs [Vue_Tabs]
    ListTab[List]
    CreateTab[Create]
    DetailTab[Detail]
  end
  Vue --> tabs
  subgraph api [OSGi]
    Servlets["Servlets_/bin/ai-practical-assessment/tickets"]
    Services[Ticket_Comment_StateMachine_Services]
    Validation[Validation_plus_ErrorDTO]
    Servlets --> Services
    Services --> Validation
  end
  Vue -->|"JSON_REST"| Servlets
  subgraph data [Persistence]
    JCR["JCR_/content/ticket-system"]
    Users[AEM_UserManager_group]
  end
  Services --> JCR
  Services --> Users
```

**Rules:** Domain logic only in **services + servlets**. Sling Models expose mount config only. One AEM page; SPA tabs in Vue (no Vue Router).

## Frontend Design

### Design system (modern support-desk)

| Token | Value | Use |
|-------|-------|-----|
| `--ts-bg` | `#F1F5F9` | Page background |
| `--ts-surface` | `#FFFFFF` | Panels / table / forms |
| `--ts-ink` | `#0F172A` | Primary text |
| `--ts-muted` | `#64748B` | Secondary text |
| `--ts-border` | `#E2E8F0` | Dividers / inputs |
| `--ts-accent` | `#0D9488` | Primary CTA / links / focus |
| `--ts-accent-hover` | `#0F766E` | Hover |
| `--ts-danger` | `#DC2626` | Errors |
| `--ts-success` | `#059669` | Success |
| `--ts-warn` | `#D97706` | Medium priority |
| `--ts-info` | `#2563EB` | Low priority / info |

- **Typography:** DM Sans (UI throughout)
- **Layout:** Top bar + tab strip + main panel (~1120px); List toolbar + table; Create form; Detail summary + actions + comments
- **Motion:** list row fade-in; accent focus ring; soft error-banner expand
- Avoid purple-gradient / cream-serif clichés

### SPA tabs

`activeTab`: `list` | `create` | `detail`; `selectedTicketId` for Detail. Optional `?tab=` / `?ticketId=` sync.

## Backend Design

- OSGi services: ticket CRUD, comments, state machine, user listing (group members), validation
- Servlets: JSON REST under `/bin/ai-practical-assessment/tickets`
- Error JSON: `{ "code", "message", "fields" }`
- Codes: `VALIDATION_ERROR`, `INVALID_TRANSITION`, `NOT_FOUND`, `FORBIDDEN`, `UNAUTHORIZED`, `INTERNAL_ERROR`

## Database Design

JCR model: [data-model.md](./data-model.md). Group ACL least privilege on `/content/ticket-system`.

## Status state machine

```mermaid
stateDiagram-v2
  [*] --> Open
  Open --> InProgress: start
  Open --> Cancelled: cancel
  InProgress --> Resolved: resolve
  InProgress --> Cancelled: cancel
  Resolved --> Closed: close
  Closed --> [*]
  Cancelled --> [*]
```

(In diagram, `InProgress` = status value `In Progress`.)

## Validation Strategy

- Shared rules FE + BE; **backend authoritative**
- Full V-* matrix in [task.md](./task.md) and [api-contract.md](./api-contract.md)
- Field max: title 120, description 4000, comment 2000
- Search: title + description

## Error Handling Strategy

- Inline field errors + form banner
- Map API `fields`/`message` to on-screen copy
- a11y: `aria-invalid`, `aria-describedby`
- See [ui-flow.md](./ui-flow.md)

## Testing Strategy Link

See [test-strategy.md](./test-strategy.md) — mandatory **JUnit 5** state-machine unit tests.
