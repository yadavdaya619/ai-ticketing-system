# UI Flow

## Route Map

| Vue route | View | Primary actions |
|---|---|---|
| `/tickets` | Dashboard | Search, filter, paginate, open ticket, create ticket |
| `/tickets/new` | Create Ticket | Validate, submit, cancel |
| `/tickets/:ticketId` | Ticket Detail | Edit, reassign, transition status, add comment |

The Vue router runs inside the AEM dashboard page at `/content/ai-ticketing-system/us/en/tickets`. Direct navigation and refresh must resolve through that AEM page.

## Main User Journey

```mermaid
flowchart TD
    Start[Open AEM ticket dashboard] --> Auth{Authenticated?}
    Auth -->|No| Login[AEM login]
    Login --> Start
    Auth -->|Yes| Load[Load ticket list]
    Load --> Result{Request result}
    Result -->|Success with data| Dashboard[Dashboard]
    Result -->|Empty| Empty[Empty state]
    Result -->|Error| Retry[List error with retry]
    Empty --> Create
    Dashboard --> Search[Search/filter/page]
    Search --> Dashboard
    Dashboard --> Create[Create ticket]
    Create --> Validate{Valid?}
    Validate -->|No| FormErrors[Show field errors]
    FormErrors --> Create
    Validate -->|Yes| Save[Submit with CSRF]
    Save -->|Success| Detail[Ticket detail]
    Save -->|Error| CreateError[Show actionable error]
    Dashboard --> Detail
    Detail --> Edit[Edit fields or assignee]
    Detail --> Transition[Choose allowed status action]
    Detail --> Comment[Add comment]
    Edit --> Conflict{Revision current?}
    Conflict -->|Yes| Detail
    Conflict -->|No| Reload[Conflict message and reload]
    Reload --> Detail
    Transition --> Allowed{Backend allows transition?}
    Allowed -->|Yes| Detail
    Allowed -->|No| TransitionError[Explain invalid transition]
    TransitionError --> Detail
    Comment --> CommentValid{Message valid?}
    CommentValid -->|Yes| Detail
    CommentValid -->|No| CommentError[Show comment validation]
    CommentError --> Detail
```

## Dashboard States

1. **Initial loading** — show a stable skeleton; disable search actions that would duplicate the first request.
2. **Loaded** — show result count context, ticket cards/table, filters, and pagination.
3. **Empty repository** — explain that no tickets exist and provide a Create Ticket action.
4. **No search matches** — retain active filters and provide a Clear Filters action.
5. **Load failure** — show a concise message and Retry action.
6. **Session expired** — direct the user to sign in again without discarding unsaved form text where practical.

## Create Ticket Flow

```mermaid
sequenceDiagram
    actor User
    participant UI as Vue UI
    participant CSRF as AEM CSRF endpoint
    participant API as Ticket API
    participant JCR as JCR

    User->>UI: Enter title, description, priority, assignee
    UI->>UI: Validate required fields
    UI->>CSRF: Request token if needed
    CSRF-->>UI: Token
    UI->>API: POST create JSON
    API->>API: Authenticate and validate
    API->>JCR: Create ticket with server fields
    JCR-->>API: Commit result
    API-->>UI: 201 + ticket
    UI-->>User: Navigate to ticket detail
```

The submit button is disabled only while a request is active. A failed request preserves user-entered values.

## Ticket Detail Flow

- Load ticket and comments.
- Display metadata and current revision.
- Offer only transitions returned as allowed actions, while relying on backend enforcement.
- Save editable fields with the observed revision.
- Refresh local state from the server response after every successful mutation.
- On `404`, show Ticket Not Found with a return-to-dashboard action.
- On `409`, explain that another user changed the ticket and offer Reload.
- On `403`, explain that the current user cannot perform the action.

## Status Actions

| Current status | Visible actions |
|---|---|
| Open | Start Progress, Cancel |
| In Progress | Resolve, Cancel |
| Resolved | Close |
| Closed | None |
| Cancelled | None |

If the backend rejects an action because the ticket changed after loading, the UI displays the backend message and reloads the current ticket before presenting new actions.

## Comment Flow

1. User enters a plain-text comment.
2. UI validates that the trimmed message is present and within the length limit.
3. UI sends the ticket's current revision with the mutation.
4. Backend verifies the ticket exists and commits the comment.
5. UI appends the returned comment and updates ticket metadata/revision.
6. On failure, the draft remains available for retry.

## Search and Filter Flow

- Debounce keyword search input.
- Reset to the first page when the keyword or status changes.
- Encode search, status, and page in route query parameters so browser navigation is meaningful.
- Ignore stale responses when a newer request has started.
- Provide a clear-all action.

## Error Presentation

| Condition | UI response |
|---|---|
| Field validation (`400`) | Inline field messages plus form summary |
| Authentication (`401`) | Sign-in-required message |
| Authorization (`403`) | Permission message; keep read-only context where allowed |
| Not found (`404`) | Ticket Not Found view |
| Version conflict (`409`) | Conflict banner with Reload action |
| Unsupported content (`415`) | Generic request error; log technical detail only in development |
| Server/unavailable (`500`/network) | Retryable error state |

## Accessibility Baseline

- All controls are keyboard accessible and have visible focus.
- Form inputs have persistent labels and associated error text.
- Status is never communicated by color alone.
- Loading and error updates use appropriate live regions.
- Dialogs, if used, trap focus and restore it on close.
- Table/card layouts remain usable at narrow viewport widths.
