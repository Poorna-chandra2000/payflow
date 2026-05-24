# Spring Boot JWT + WebSocket — Role-Based Auth + Private Notifications

## Stack
- Spring Boot 3.2 + Spring Security 6
- JJWT 0.12.3 (HS256 signed tokens)
- Spring WebSocket + STOMP (SockJS)
- H2 in-memory DB (swap for Postgres in prod)
- Java 17

---

## Architecture at a Glance

```
Client → POST /api/auth/login → JWT token
Client → Add "Authorization: Bearer <token>" to every REST call
Client → Connect WS: ws://localhost:8080/ws?token=<token>
Admin  → POST /api/notify/{username} → ONLY that user gets notified via WS
```

---

## Run

```bash
cd jwt-ws-demo
mvn spring-boot:run
```

Server starts at `http://localhost:8080`
Open `http://localhost:8080/index.html` for the test UI.

---

## Pre-seeded Users

| Username | Password     | Role             |
|----------|-------------|-----------------|
| admin    | Admin@1234  | ROLE_ADMIN + ROLE_USER |
| alice    | Alice@1234  | ROLE_USER       |
| bob      | Bob@12345   | ROLE_USER       |

---

## API Reference

### Auth
```
POST /api/auth/register   { "username": "...", "password": "..." }
POST /api/auth/login      { "username": "...", "password": "..." }
```
Both return:
```json
{ "token": "eyJ...", "username": "alice", "roles": ["ROLE_USER"] }
```

### Notifications (Admin only)
```
POST /api/notify/{username}
Headers: Authorization: Bearer <admin-token>
Body:    "hi"

→ ONLY that specific user receives the WS notification
→ Returns 403 if caller is not ROLE_ADMIN
```

---

## WebSocket Flow

1. Client connects: `new SockJS('http://localhost:8080/ws?token=JWT')`
2. Server validates JWT in `JwtHandshakeInterceptor` — rejects if invalid
3. `UserPrincipalHandshakeHandler` sets the Principal from the JWT username
4. Client subscribes to: `/user/queue/notifications`
5. Admin calls REST → `convertAndSendToUser(username, "/queue/notifications", msg)`
6. Spring routes message ONLY to that user's session — nobody else sees it

---

## Security Design Decisions

| Decision | Why |
|----------|-----|
| `OncePerRequestFilter` for JWT | Runs once per HTTP request, efficient |
| `@PreAuthorize("hasRole('ADMIN')")` | Declarative, enforced at method level |
| `SessionCreationPolicy.STATELESS` | No server-side sessions, fully JWT-driven |
| `convertAndSendToUser()` | Spring internally prefixes with `/user/{username}` so other users cannot receive |
| JWT passed as query param for WS | HTTP headers not available during WS handshake |
| BCrypt cost factor 12 | Balance between security and performance |
| Roles in JWT claims | Avoid DB hit on every request for authorization |

---

## Production Checklist

- [ ] Replace H2 with PostgreSQL
- [ ] Load `app.jwt.secret` from environment variable (never hardcode)
- [ ] Add HTTPS / TLS termination
- [ ] Replace simple broker with RabbitMQ or Redis for horizontal scaling
- [ ] Add refresh token endpoint
- [ ] Enable rate limiting on `/api/auth/login`
- [ ] Set short JWT expiry (15min) + use refresh tokens
- [ ] Remove H2 console (`spring.h2.console.enabled: false`)
- [ ] Restrict CORS to your actual domain
- [ ] Remove `DataInitializer` or protect it with profiles
