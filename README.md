# Event Photo Management — Week 1

A production-oriented full-stack application for creating events, generating
per-event QR codes, and letting guests sign in with Google after scanning a
QR code. Built with Spring Boot 3 (Java 21) on the backend and Angular 19 +
Angular Material on the frontend.

## Repository Layout

```
.
├── event-photo-backend/     Spring Boot REST API
│   ├── src/main/java/com/eventphoto/
│   │   ├── config/           Security, CORS, OpenAPI config
│   │   ├── controller/       REST controllers
│   │   ├── dto/               Request/response DTOs
│   │   ├── entity/           JPA entities
│   │   ├── exception/        Custom exceptions + global handler
│   │   ├── mapper/            Entity <-> DTO mapping
│   │   ├── repository/       Spring Data JPA repositories
│   │   ├── security/          JWT + OAuth2 success handler
│   │   └── service/           Business logic
│   ├── src/main/resources/application.yml
│   ├── database/schema.sql
│   ├── .env.example
│   └── pom.xml
│
└── event-photo-frontend/    Angular 19 SPA
    ├── src/app/
    │   ├── core/              Services, guards, interceptors, models
    │   ├── features/          Route-level components (auth, events)
    │   └── shared/             Reusable components (navbar, dialogs)
    ├── src/environments/
    └── package.json
```

## Features (Week 1 scope)

1. **Event CRUD** — Admins create/read/update/delete events (name,
   description, date, venue, organizer). Server-side validation via
   Bean Validation; client-side validation via Angular Reactive Forms.
2. **QR Code Generation** — Every event automatically gets a unique,
   cryptographically random token embedded in a QR code (ZXing). Scanning
   the code opens `{frontend}/check-in?token=...`, which resolves to the
   event and Google Sign-In. QR codes can be regenerated (invalidating the
   old one) at any time.
3. **Google Sign-In + JWT** — After scanning a QR code, guests are sent
   through Google OAuth2. On success, the backend upserts the user, links
   them to the scanned event (`event_users`), issues a JWT, and redirects
   back to the Angular app, which stores the token and fetches the profile.

## Database Schema

Four core tables — see `event-photo-backend/database/schema.sql` for full DDL:

- **events** — event details, one row per event.
- **users** — Google-authenticated users (name, email, picture, role).
- **event_users** — join table linking users to the events they've checked into.
- **qr_tokens** — one or more QR tokens per event; only one is `active` at a time.

Hibernate is configured with `ddl-auto: update`, so tables are created
automatically on first run — the SQL script is provided for reference/manual
provisioning/CI.

---

## Getting Started

### Prerequisites
- Java 21+, Maven 3.9+
- Node.js 20+, npm 10+, Angular CLI 19 (`npm i -g @angular/cli`)
- MySQL 8 running locally (or via Docker)
- A Google Cloud OAuth 2.0 Client ID (Web application) — see below

### 1. Google OAuth2 Setup
1. Go to [Google Cloud Console → Credentials](https://console.cloud.google.com/apis/credentials).
2. Create an **OAuth 2.0 Client ID** (Application type: Web application).
3. Authorized redirect URI: `http://localhost:8080/login/oauth2/code/google`
4. Authorized JavaScript origin: `http://localhost:4200`
5. Copy the generated Client ID and Client Secret.

### 2. Database
```sql
CREATE DATABASE event_photo_db CHARACTER SET utf8mb4;
```
(Or simply let Hibernate auto-create it — `createDatabaseIfNotExist=true` is
already set in the JDBC URL.)

### 3. Backend
```bash
cd event-photo-backend
cp .env.example .env      # then edit .env with your DB + Google credentials
# Export the variables (or configure them in your IDE / systemd unit):
export $(cat .env | xargs)
mvn clean install
mvn spring-boot:run
```
The API starts on `http://localhost:8080`.
Swagger UI: `http://localhost:8080/swagger-ui.html`

### 4. Frontend
```bash
cd event-photo-frontend
npm install
npm start
```
The app starts on `http://localhost:4200`.

Update `src/environments/environment.ts` if your backend runs on a different
host/port.

### 5. Try it out
1. Open `http://localhost:4200` → redirected to `/login`.
2. Sign in with Google (this makes you a `GUEST` by default).
3. To create events, promote your user to `ADMIN` directly in the `users`
   table (`UPDATE users SET role='ADMIN' WHERE email='you@example.com';`),
   then log out/in again.
4. As an admin, create an event — a QR code is generated automatically and
   shown on the event detail page.
5. Scan the QR (or open its `checkInUrl` on another device/incognito
   window) to simulate a guest joining via Google Sign-In.

---

## Environment Variables (Backend)

| Variable | Description | Default |
|---|---|---|
| `DB_HOST`, `DB_PORT`, `DB_NAME`, `DB_USERNAME`, `DB_PASSWORD` | MySQL connection | `localhost:3306/event_photo_db` |
| `SERVER_PORT` | API port | `8080` |
| `JWT_SECRET` | Base64-encoded HMAC key (256-bit min) | dev placeholder — **change in production** |
| `JWT_EXPIRATION_MS` | Token lifetime | `86400000` (24h) |
| `GOOGLE_CLIENT_ID` / `GOOGLE_CLIENT_SECRET` | Google OAuth2 credentials | — |
| `FRONTEND_BASE_URL` | Angular app origin, used for CORS + OAuth redirects | `http://localhost:4200` |
| `QR_CHECK_IN_BASE_URL` | URL encoded into QR codes | `http://localhost:4200/check-in` |

## Security Notes

- Stateless JWT auth (`SessionCreationPolicy.STATELESS`); the JWT filter
  runs before Spring Security's default auth filter.
- `ADMIN` role is required for all event/QR mutation endpoints; `GUEST`
  (the default role on first Google login) can only read events.
- CORS is locked to `app.frontend.base-url`.
- QR tokens are single-use-per-regeneration: regenerating invalidates the
  previous token so old printed/shared QR codes stop working.

## API Documentation

See [`API_DOCUMENTATION.md`](./API_DOCUMENTATION.md) for the full REST API
reference, or browse the live Swagger UI at `/swagger-ui.html` once the
backend is running.

## Roadmap (beyond Week 1)
Photo upload/storage, gallery views, per-event albums, guest photo
moderation, push notifications, and analytics are planned for subsequent
sprints and are intentionally out of scope for this milestone.
