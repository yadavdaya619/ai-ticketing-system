# Data Model

## Domain Model

```mermaid
erDiagram
    AEM_USER ||--o{ TICKET : creates
    AEM_USER ||--o{ TICKET : assigned_to
    AEM_USER ||--o{ COMMENT : writes
    TICKET ||--o{ COMMENT : contains

    AEM_USER {
        string id PK
        string name
        string email
        string role
    }

    TICKET {
        uuid id PK
        string title
        string description
        enum priority
        enum status
        string assignedTo FK
        string createdBy FK
        datetime createdAt
        datetime updatedAt
        long revision
    }

    COMMENT {
        uuid id PK
        uuid ticketId FK
        string message
        string createdBy FK
        datetime createdAt
    }
```

`AEM_USER` is not duplicated into the ticket repository. User IDs reference AEM authorizables and are resolved for display through the eligible-users service.

## JCR Structure

```text
/content/ai-ticketing-system
├── api
│   ├── tickets
│   │   └── sling:resourceType = "ai-ticketing-system/api/tickets"
│   └── users
│       └── sling:resourceType = "ai-ticketing-system/api/users"
├── data
│   └── tickets
│       └── {ticketUuid}
│           ├── id
│           ├── title
│           ├── description
│           ├── priority
│           ├── status
│           ├── assignedTo
│           ├── createdBy
│           ├── createdAt
│           ├── updatedAt
│           ├── revision
│           └── comments
│               └── {commentUuid}
│                   ├── id
│                   ├── ticketId
│                   ├── message
│                   ├── createdBy
│                   └── createdAt
└── us
    └── en
        └── tickets
            └── jcr:content
                └── root
                    └── ticket-dashboard
```

The API resources and page are deployed through content packages. Only `/content/ai-ticketing-system/data/tickets` is mutated by application runtime code.

## Ticket Properties

| Property | JCR type | Required | Source | Rules |
|---|---|---:|---|---|
| `id` | String | Yes | Backend | UUID; immutable |
| `title` | String | Yes | User | Trimmed; 1–150 characters |
| `description` | String | Yes | User | Trimmed; 1–5000 characters |
| `priority` | String | Yes | User | `LOW`, `MEDIUM`, `HIGH`, `CRITICAL` |
| `status` | String | Yes | Backend/state action | Starts `OPEN`; transition policy enforced |
| `assignedTo` | String | No | User | Existing eligible AEM authorizable ID |
| `createdBy` | String | Yes | Backend | Authenticated principal; immutable |
| `createdAt` | Date | Yes | Backend | UTC; immutable |
| `updatedAt` | Date | Yes | Backend | UTC; updated on every mutation |
| `revision` | Long | Yes | Backend | Starts at 1; incremented atomically |

## Comment Properties

| Property | JCR type | Required | Source | Rules |
|---|---|---:|---|---|
| `id` | String | Yes | Backend | UUID; immutable |
| `ticketId` | String | Yes | Backend | Must equal parent ticket ID |
| `message` | String | Yes | User | Plain text; trimmed; 1–2000 characters |
| `createdBy` | String | Yes | Backend | Authenticated principal |
| `createdAt` | Date | Yes | Backend | UTC; immutable |

## Status Model

```mermaid
stateDiagram-v2
    [*] --> Open
    Open --> InProgress: start work
    Open --> Cancelled: cancel
    InProgress --> Resolved: resolve
    InProgress --> Cancelled: cancel
    Resolved --> Closed: close
    Closed --> [*]
    Cancelled --> [*]
```

## Integrity Rules

1. Ticket IDs and comment IDs are globally unique.
2. A comment is created only when its parent ticket exists.
3. Comments are stored below their ticket, preventing orphaned comments in the supported no-delete model.
4. Client values for IDs, creator fields, timestamps, current status, and persisted revision are never trusted.
5. An update commits only when its expected revision equals the current repository revision.
6. Closed and Cancelled are terminal states.
7. A failed validation, authorization, or concurrency check causes no repository changes.

## Query Model

The list operation returns tickets in descending `updatedAt` order and may apply:

- A case-insensitive keyword match against title and description.
- An exact status filter.
- A bounded page offset/cursor and page size.

Initial API requests are capped at 100 results. Query performance must be checked against the AEM SDK query explanation tools before adding an index. Any required index definition belongs in `ui.apps/src/main/content/jcr_root/oak:index/` and is deployed immutably.
