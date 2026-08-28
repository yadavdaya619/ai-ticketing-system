# API Contract

Support Ticket Management System — AEM as a Cloud Service

All endpoints are resource-type Sling servlets on packaged API nodes under `/content/ai-ticketing-system/api`.

## Common Rules

| Rule | Detail |
|---|---|
| Authentication | AEM session required; `401` if anonymous |
| CSRF | All mutations require `CSRF-Token: <token>` header (token from `/libs/granite/csrf/token.json`) |
| Content-Type | Mutations require `Content-Type: application/json` |
| Caching | All responses send `Cache-Control: private, no-store` |
| Revision | Update, status, and comment mutations send `revision` matching the last read value; mismatch → `409` |
| Server fields | `id`, `createdBy`, `createdAt`, `updatedAt`, `titleLower`, `revision` are never accepted from the client |

## Shared Types

### Ticket Object

```json
{
  "id": "550e8400-e29b-41d4-a716-446655440000",
  "title": "Login button unresponsive",
  "description": "Clicking the login button does nothing on Chrome 126.",
  "priority": "HIGH",
  "status": "OPEN",
  "assignedTo": "daya-user",
  "createdBy": "admin",
  "createdAt": "2026-08-24T09:30:00Z",
  "updatedAt": "2026-08-24T09:30:00Z",
  "revision": 1
}
```

`priority` values: `LOW` | `MEDIUM` | `HIGH` | `CRITICAL`  
`status` values: `OPEN` | `IN_PROGRESS` | `RESOLVED` | `CLOSED` | `CANCELLED`

### Comment Object

```json
{
  "id": "c1a2b3c4-0000-0000-0000-000000000001",
  "ticketId": "550e8400-e29b-41d4-a716-446655440000",
  "message": "Reproduced on Windows 11. Assigning to front-end team.",
  "createdBy": "daya-user",
  "createdAt": "2026-08-24T10:00:00Z"
}
```

### User Object

```json
{
  "id": "daya-user",
  "name": "Daya Yadav",
  "email": "yadavdaya@gmail.com"
}
```

### Error Object

```json
{
  "status": 400,
  "code": "VALIDATION_FAILED",
  "message": "One or more fields are invalid.",
  "fieldErrors": {
    "title": "Title must be between 1 and 150 characters.",
    "priority": "Priority is required."
  }
}
```

`fieldErrors` is present only for `VALIDATION_FAILED`. All other codes omit it.

### Stable Error Codes

| Code | HTTP Status | Meaning |
|---|---|---|
| `VALIDATION_FAILED` | 400 | One or more request fields failed validation |
| `INVALID_TRANSITION` | 400 | Status transition is not allowed from the current state |
| `TICKET_READ_ONLY` | 400 | Field update on a Closed or Cancelled ticket |
| `COMMENT_NOT_ALLOWED` | 400 | Comment attempted on a Cancelled ticket |
| `PAGE_SIZE_EXCEEDED` | 400 | `pageSize` is greater than 50 |
| `INVALID_ASSIGNEE` | 400 | `assignedTo` is not a member of `ticket-agents` |
| `TICKET_VERSION_CONFLICT` | 409 | Submitted `revision` differs from current repository value |
| `TICKET_NOT_FOUND` | 404 | No ticket with the given ID exists |
| `UNSUPPORTED_MEDIA_TYPE` | 415 | Mutation request is missing `Content-Type: application/json` |
| `UNAUTHORIZED` | 401 | Request is not authenticated |
| `INTERNAL_ERROR` | 500 | Unexpected server-side failure |

---

## Endpoint 1 — List / Search Tickets

**Method:** `GET`  
**URL:** `/content/ai-ticketing-system/api/tickets.list.json`

### Query Parameters

| Parameter | Type | Required | Constraints | Default |
|---|---|---|---|---|
| `q` | string | No | Trimmed; max 200 chars; matches title case-insensitively | — |
| `status` | string | No | Exact enum: `OPEN`, `IN_PROGRESS`, `RESOLVED`, `CLOSED`, `CANCELLED` | — (all statuses) |
| `page` | integer | No | ≥ 1 | 1 |
| `pageSize` | integer | No | 1–50 | 20 |

### Success Response — `200 OK`

```json
{
  "items": [
    {
      "id": "550e8400-e29b-41d4-a716-446655440000",
      "title": "Login button unresponsive",
      "description": "Clicking the login button does nothing on Chrome 126.",
      "priority": "HIGH",
      "status": "OPEN",
      "assignedTo": "daya-user",
      "createdBy": "admin",
      "createdAt": "2026-08-24T09:30:00Z",
      "updatedAt": "2026-08-24T09:30:00Z",
      "revision": 1
    }
  ],
  "page": 1,
  "pageSize": 20,
  "hasMore": false
}
```

`items` is `[]` when no tickets match (not an error).

### Error Responses

| HTTP | Code | Condition |
|---|---|---|
| 400 | `VALIDATION_FAILED` | `status` value not a valid enum |
| 400 | `PAGE_SIZE_EXCEEDED` | `pageSize` > 50 |
| 401 | `UNAUTHORIZED` | Not authenticated |

---

## Endpoint 2 — Create Ticket

**Method:** `POST`  
**URL:** `/content/ai-ticketing-system/api/tickets.create.json`

### Request Headers

```
Content-Type: application/json
CSRF-Token: <token>
```

### Request Body

```json
{
  "title": "Login button unresponsive",
  "description": "Clicking the login button does nothing on Chrome 126.",
  "priority": "HIGH",
  "assignedTo": "daya-user"
}
```

`assignedTo` is optional. Omit or set `null` for unassigned.

### Success Response — `201 Created`

```json
{
  "id": "550e8400-e29b-41d4-a716-446655440000",
  "title": "Login button unresponsive",
  "description": "Clicking the login button does nothing on Chrome 126.",
  "priority": "HIGH",
  "status": "OPEN",
  "assignedTo": "daya-user",
  "createdBy": "admin",
  "createdAt": "2026-08-24T09:30:00Z",
  "updatedAt": "2026-08-24T09:30:00Z",
  "revision": 1
}
```

### Validation Rules

| Field | Rule |
|---|---|
| `title` | Required; trimmed; 1–150 characters |
| `description` | Required; trimmed; 1–4000 characters |
| `priority` | Required; must be `LOW`, `MEDIUM`, `HIGH`, or `CRITICAL` |
| `assignedTo` | Optional; if present, must be an enabled member of group `ticket-agents` |

### Error Responses

| HTTP | Code | Condition |
|---|---|---|
| 400 | `VALIDATION_FAILED` | Any validation rule fails; `fieldErrors` present |
| 400 | `INVALID_ASSIGNEE` | `assignedTo` is not in `ticket-agents` |
| 401 | `UNAUTHORIZED` | Not authenticated |
| 415 | `UNSUPPORTED_MEDIA_TYPE` | Missing `Content-Type: application/json` |

---

## Endpoint 3 — Read Ticket

**Method:** `GET`  
**URL:** `/content/ai-ticketing-system/api/tickets.item.json/{ticketId}`

`{ticketId}` is the UUID suffix after `.json/`.

### Success Response — `200 OK`

Full ticket object (see Shared Types).

### Error Responses

| HTTP | Code | Condition |
|---|---|---|
| 400 | `VALIDATION_FAILED` | `ticketId` is not a valid UUID |
| 401 | `UNAUTHORIZED` | Not authenticated |
| 404 | `TICKET_NOT_FOUND` | No ticket with that ID |

---

## Endpoint 4 — Update Ticket

**Method:** `PUT`  
**URL:** `/content/ai-ticketing-system/api/tickets.item.json/{ticketId}`

### Request Headers

```
Content-Type: application/json
CSRF-Token: <token>
```

### Request Body

```json
{
  "title": "Login button unresponsive on Chrome",
  "description": "Updated: also fails on Edge 126.",
  "priority": "CRITICAL",
  "assignedTo": "daya-user",
  "revision": 1
}
```

Send only fields to update; `revision` is always required. Status cannot be updated through this endpoint — use Endpoint 5.

### Success Response — `200 OK`

Full updated ticket object. `revision` is incremented by the backend.

### Validation Rules

| Field | Rule |
|---|---|
| `title` | If present: trimmed; 1–150 characters |
| `description` | If present: trimmed; 1–4000 characters |
| `priority` | If present: valid enum |
| `assignedTo` | If present: enabled `ticket-agents` member or `null` to unassign |
| `revision` | Required; must equal current repository value |

### Error Responses

| HTTP | Code | Condition |
|---|---|---|
| 400 | `VALIDATION_FAILED` | Field validation fails |
| 400 | `INVALID_ASSIGNEE` | `assignedTo` not in `ticket-agents` |
| 400 | `TICKET_READ_ONLY` | Ticket status is `CLOSED` or `CANCELLED` |
| 401 | `UNAUTHORIZED` | Not authenticated |
| 404 | `TICKET_NOT_FOUND` | No ticket with that ID |
| 409 | `TICKET_VERSION_CONFLICT` | `revision` does not match current value |
| 415 | `UNSUPPORTED_MEDIA_TYPE` | Missing `Content-Type: application/json` |

---

## Endpoint 5 — Transition Status

**Method:** `POST`  
**URL:** `/content/ai-ticketing-system/api/tickets.status.json/{ticketId}`

### Request Headers

```
Content-Type: application/json
CSRF-Token: <token>
```

### Request Body

```json
{
  "status": "IN_PROGRESS",
  "revision": 1
}
```

### Allowed Transitions

| From | Allowed `status` values |
|---|---|
| `OPEN` | `IN_PROGRESS`, `CANCELLED` |
| `IN_PROGRESS` | `RESOLVED`, `CANCELLED` |
| `RESOLVED` | `CLOSED` |
| `CLOSED` | — (none) |
| `CANCELLED` | — (none) |

### Success Response — `200 OK`

Full updated ticket object with new `status` and incremented `revision`.

### Validation Rules

| Field | Rule |
|---|---|
| `status` | Required; must be a valid `TicketStatus` enum value |
| `revision` | Required; must equal current repository value |

### Error Responses

| HTTP | Code | Condition |
|---|---|---|
| 400 | `VALIDATION_FAILED` | `status` is not a valid enum value |
| 400 | `INVALID_TRANSITION` | Transition not allowed from current status |
| 401 | `UNAUTHORIZED` | Not authenticated |
| 404 | `TICKET_NOT_FOUND` | No ticket with that ID |
| 409 | `TICKET_VERSION_CONFLICT` | `revision` does not match current value |
| 415 | `UNSUPPORTED_MEDIA_TYPE` | Missing `Content-Type: application/json` |

---

## Endpoint 6 — List Comments

**Method:** `GET`  
**URL:** `/content/ai-ticketing-system/api/tickets.comments.json/{ticketId}`

Returns all comments for a ticket ordered by `createdAt` ascending. No pagination (bounded by ticket lifetime; enforced by max comment length).

### Success Response — `200 OK`

```json
{
  "ticketId": "550e8400-e29b-41d4-a716-446655440000",
  "items": [
    {
      "id": "c1a2b3c4-0000-0000-0000-000000000001",
      "ticketId": "550e8400-e29b-41d4-a716-446655440000",
      "message": "Reproduced on Windows 11.",
      "createdBy": "daya-user",
      "createdAt": "2026-08-24T10:00:00Z"
    }
  ]
}
```

`items` is `[]` when no comments exist.

### Error Responses

| HTTP | Code | Condition |
|---|---|---|
| 401 | `UNAUTHORIZED` | Not authenticated |
| 404 | `TICKET_NOT_FOUND` | No ticket with that ID |

---

## Endpoint 7 — Add Comment

**Method:** `POST`  
**URL:** `/content/ai-ticketing-system/api/tickets.comments.json/{ticketId}`

### Request Headers

```
Content-Type: application/json
CSRF-Token: <token>
```

### Request Body

```json
{
  "message": "Reproduced on Windows 11. Assigning to front-end team.",
  "revision": 1
}
```

`revision` is the ticket's current revision (comments increment the ticket revision).

### Success Response — `201 Created`

```json
{
  "id": "c1a2b3c4-0000-0000-0000-000000000001",
  "ticketId": "550e8400-e29b-41d4-a716-446655440000",
  "message": "Reproduced on Windows 11. Assigning to front-end team.",
  "createdBy": "daya-user",
  "createdAt": "2026-08-24T10:00:00Z"
}
```

### Validation Rules

| Field | Rule |
|---|---|
| `message` | Required; trimmed; 1–2000 characters |
| `revision` | Required; must equal current ticket revision |

### Error Responses

| HTTP | Code | Condition |
|---|---|---|
| 400 | `VALIDATION_FAILED` | `message` fails validation |
| 400 | `COMMENT_NOT_ALLOWED` | Ticket status is `CANCELLED` |
| 401 | `UNAUTHORIZED` | Not authenticated |
| 404 | `TICKET_NOT_FOUND` | No ticket with that ID |
| 409 | `TICKET_VERSION_CONFLICT` | `revision` does not match current value |
| 415 | `UNSUPPORTED_MEDIA_TYPE` | Missing `Content-Type: application/json` |

---

## Endpoint 8 — List Eligible Users

**Method:** `GET`  
**URL:** `/content/ai-ticketing-system/api/users.list.json`

Returns members of the AEM group `ticket-agents`. Used to populate the assignee dropdown. Loaded once per Vue session.

### Success Response — `200 OK`

```json
{
  "items": [
    {
      "id": "daya-user",
      "name": "Daya Yadav",
      "email": "yadavdaya@gmail.com"
    },
    {
      "id": "admin",
      "name": "Administrator",
      "email": ""
    }
  ]
}
```

Sorted by `name` ascending. Maximum 100 items. Disabled users and system users (`rep:systemUser`) are excluded.

### Error Responses

| HTTP | Code | Condition |
|---|---|---|
| 401 | `UNAUTHORIZED` | Not authenticated |

---

## CSRF Token Retrieval

Before any mutation, the Vue client must fetch a fresh token:

```
GET /libs/granite/csrf/token.json
```

Response:

```json
{ "token": "eyJleHAiOjE3NTQ..." }
```

Include the token in all mutation requests as the `CSRF-Token` header. The token is short-lived; re-fetch after a `403` on a mutation.
