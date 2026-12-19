# LinkLite — URL Shortener with Analytics

A Java 21 / Spring Boot / MongoDB URL shortener with JWT authentication, custom aliases, expiration, click events, QR codes, and a responsive HTML/CSS/JavaScript dashboard.

## Requirements
- JDK 21
- Maven 3.9+ (or use the Maven wrapper if you add one)
- MongoDB Community running locally, or a MongoDB Atlas connection string
- VS Code with Extension Pack for Java (recommended)

## Run locally
1. Extract the ZIP and open the `linklite` folder in VS Code.
2. Start MongoDB locally, or create an Atlas database.
3. Copy `.env.example` to `.env` and set `MONGODB_URI`, a strong `JWT_SECRET` (at least 32 bytes), `APP_BASE_URL`, and `FRONTEND_ORIGIN`. Spring Boot does not automatically load `.env`; export these variables in your terminal or configure them in your VS Code launch environment.
4. From the project root run:
   ```bash
   mvn clean test
   mvn spring-boot:run
   ```
5. Open http://localhost:8080. Register an account, then use the dashboard.

### Windows PowerShell environment example
```powershell
$env:MONGODB_URI="mongodb://localhost:27017/linklite"
$env:JWT_SECRET="replace-with-a-long-random-secret-of-at-least-32-bytes"
$env:APP_BASE_URL="http://localhost:8080"
$env:FRONTEND_ORIGIN="http://localhost:8080"
mvn spring-boot:run
```

## Main API
- `POST /api/auth/register` and `POST /api/auth/login`
- `POST /api/urls`, `GET /api/urls`, `GET /api/urls/{id}`, `PUT /api/urls/{id}`, `DELETE /api/urls/{id}`
- `PATCH /api/urls/{id}/status`, `GET /api/urls/check-alias?alias=...`
- `GET /api/urls/{id}/analytics`, `GET /api/dashboard/summary`, `GET /api/urls/{id}/qr`
- `GET /{shortCode}` performs a public 302 redirect and records a click.

Private APIs require `Authorization: Bearer <JWT>`. API errors use a JSON `{ "error": "..." }` shape.

## Design notes / limitations
- MongoDB unique indexes are declared on user email and short code. Ensure indexes are created by MongoDB/Spring Data at startup; for production, manage indexes through a migration/deployment step.
- Click events store timestamp, referrer, and coarse user-agent-derived device/browser categories. Raw IP addresses are not stored. Referrers may contain identifying query strings; review/normalize them for your privacy policy before public deployment.
- The analytics page currently visualizes daily counts and device breakdown. Events are raw clicks, not unique visitors.
- JWT logout is client-side token removal. There is no server-side revocation list.
- The implementation includes validation and ownership checks. Production deployment should additionally add a distributed rate limiter, stricter URL/SSRF policy, audit logging, HTTPS, secrets management, and operational monitoring.
- The frontend is served by Spring Boot from `src/main/resources/static`; this keeps local setup simple while retaining a REST API boundary.
- A custom alias is globally unique. Existing short codes cannot be edited after creation in this version; original destination and expiration can be edited.

## Tests
JUnit/Spring Boot test dependencies are configured. Run `mvn test`. Do not treat tests as passed until they have been executed in your environment.
