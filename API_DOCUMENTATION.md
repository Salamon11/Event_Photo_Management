# API Documentation — Event Photo Management

Base URL (local): `http://localhost:8080`
Interactive docs: `http://localhost:8080/swagger-ui.html`

All authenticated endpoints expect:
```
Authorization: Bearer <JWT>
```

---

## Auth

### `POST /api/auth/qr-login-init`
Public. Called by the frontend right before redirecting to Google, to stash
the scanned QR token in a short-lived cookie so it can be linked to the
event after login.

**Query params:** `token` (string, required — the QR token)
**Response:** `200 OK`, no body. Sets `qr_token` cookie (5 min TTL).

### `GET /oauth2/authorization/google`
Public. Initiates the Google OAuth2 login flow (provided by Spring Security
OAuth2 Client — not a custom controller). Browser should be redirected here
directly (`window.location.href = ...`), not called via AJAX.

**On success**, the backend redirects the browser to:
```
{FRONTEND_BASE_URL}/auth/callback?token=<JWT>&eventId=<uuid, optional>
```

### `GET /api/auth/me`
Authenticated. Returns the current user's profile.

**Response `200 OK`:**
```json
{
  "userId": "b3f1...",
  "name": "Jane Doe",
  "email": "jane@example.com",
  "profilePicture": "https://lh3.googleusercontent.com/...",
  "role": "GUEST"
}
```

---

## Events

### `POST /api/events`
**Role:** `ADMIN`. Creates an event and automatically generates its QR code.

**Request body:**
```json
{
  "eventName": "Annual Tech Conference",
  "description": "A gathering of tech enthusiasts.",
  "eventDate": "2026-09-15",
  "venue": "Grand Convention Center",
  "organizerName": "Acme Events Co."
}
```

**Validation:**
| Field | Rules |
|---|---|
| eventName | required, ≤150 chars |
| description | optional, ≤2000 chars |
| eventDate | required, today or future |
| venue | required, ≤255 chars |
| organizerName | required, ≤150 chars |

**Response `201 Created`:**
```json
{
  "eventId": "b6b2b7c0-...-...",
  "eventName": "Annual Tech Conference",
  "description": "A gathering of tech enthusiasts.",
  "eventDate": "2026-09-15",
  "venue": "Grand Convention Center",
  "organizerName": "Acme Events Co.",
  "createdBy": "admin@example.com",
  "createdAt": "2026-07-01T10:15:30",
  "updatedAt": "2026-07-01T10:15:30",
  "qrCodeUrl": "data:image/png;base64,iVBORw0KGgoAAAANSUhEUgA...",
  "checkInUrl": "http://localhost:4200/check-in?token=af31c9..."
}
```

### `GET /api/events`
**Role:** Authenticated (any role). Lists all events (without QR data, for
performance — fetch details per event to get the QR).

**Response `200 OK`:** array of event objects (as above, `qrCodeUrl`/`checkInUrl` omitted).

### `GET /api/events/{eventId}`
**Role:** Authenticated. Returns full event details including current QR code.

**Response:** `200 OK` (event object) | `404 Not Found`

### `PUT /api/events/{eventId}`
**Role:** `ADMIN`. Updates an event. Same request body/validation as create.

**Response:** `200 OK` (updated event) | `404 Not Found` | `400 Bad Request`

### `DELETE /api/events/{eventId}`
**Role:** `ADMIN`. Deletes an event and cascades to its QR tokens and event_users rows.

**Response:** `204 No Content` | `404 Not Found`

---

## QR Codes

### `GET /api/qr/event/{eventId}`
**Role:** `ADMIN`. Returns the currently active QR code for an event.

**Response `200 OK`:**
```json
{
  "qrId": "1a2b...",
  "eventId": "b6b2b7c0-...",
  "token": "af31c9...",
  "qrImageBase64": "data:image/png;base64,...",
  "checkInUrl": "http://localhost:4200/check-in?token=af31c9...",
  "active": true,
  "createdAt": "2026-07-01T10:15:30",
  "expiresAt": null
}
```

### `POST /api/qr/event/{eventId}/regenerate`
**Role:** `ADMIN`. Invalidates the current QR token and issues a new one.
Any previously printed/shared QR code stops working immediately.

**Response `200 OK`:** new QR token object (same shape as above).

### `GET /api/qr/scan/{token}`
Public. Resolves a scanned token to its event ID. Used by the frontend's
`/check-in` page before kicking off the Google login flow.

**Response `200 OK`:**
```json
{ "eventId": "b6b2b7c0-...", "token": "af31c9..." }
```
**Errors:** `401 Unauthorized` if the token is invalid/inactive.

---

## Error Format

All errors follow a consistent shape:
```json
{
  "timestamp": "2026-07-01T10:20:00",
  "status": 400,
  "error": "Bad Request",
  "message": "Validation failed",
  "path": "/api/events",
  "details": ["Event name is required", "Venue is required"]
}
```

| Status | Meaning |
|---|---|
| 400 | Validation error / malformed request |
| 401 | Missing/invalid/expired JWT, or invalid QR token |
| 403 | Authenticated but insufficient role (e.g. GUEST calling an ADMIN endpoint) |
| 404 | Resource not found |
| 409 | Duplicate resource conflict |
| 500 | Unexpected server error |
