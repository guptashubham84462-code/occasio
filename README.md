# Occasio

Occasio brings event ticketing and paid event work into one application. Participants can book an **Enjoy Event** or apply for a **Work-Pay Event**. Organizers manage capacity, applications and attendance. Administrators review organizers, events and disputes.

## Workflows

| Role | Typical workflow |
| --- | --- |
| Participant | Register, verify email, sign in, discover events, book tickets and present a QR code. Apply for shifts, view work passes, track payment reports and raise disputes. |
| Organizer | Submit verification, manage credits, create an event, submit it for review and manage applications. Scan tickets for one-time entry or work passes for check-in and check-out. Report worker payments. |
| Admin | Sign in through the admin page, review organizer submissions and event approvals, monitor activity, and resolve disputes. |

Email OTPs support verification and recovery. The backend enforces role and ownership checks, rotates refresh tokens and records scan outcomes. Worker payment reporting records status without transferring funds. **Razorpay and AWS S3 remain disabled by default and await external verification.**

## Architecture

The static HTML, CSS and JavaScript frontend uses a centralized HTTP client and data store. Spring Boot controllers validate DTOs, services enforce business rules and transactions, and Spring Data JPA repositories persist data in MySQL. Flyway owns the schema. Hibernate validates it at startup.

```text
Occasio_Frontend/
  assets/                 CSS, JavaScript, local fonts and images
  participant/            Tickets, applications and work passes
  organizer/              Event management and attendance scanner
  admin/                  Review and management screens
occasio-backend/
  .mvn/                   Maven Wrapper configuration
  src/main/java/          Java 21 Spring Boot API and security
  src/main/resources/     Profiles and db/migration SQL
  src/test/               Unit and MySQL integration tests
  Dockerfile              Multi-stage API image
  docker-compose.yml      Local MySQL and optional API
.github/workflows/ci.yml  Frontend syntax and backend verification
```

## Run locally

Use JDK 21 and MySQL 8.4. The Maven Wrapper is included. Python 3 is one option for serving the frontend. Run the following commands from the repository root unless specified.

### 1. Configure the backend

Enter `occasio-backend`. Copy `.env.example` to `.env` only if you do not already have one. Keep this file private. The dev profile reads plain, unquoted Java properties.

- Set `DB_URL`, `DB_USER` and `DB_PASSWORD` for a dedicated application database user. For Compose also set a separate `MYSQL_ROOT_PASSWORD`.
- Generate three independent random 32-byte values, each encoded in Base64, for `JWT_SECRET_BASE64`, `OTP_PEPPER` and `QR_ENCRYPTION_KEY_BASE64`. See the [backend setup](occasio-backend/README.md) for generation commands. Keep keys stable across restarts.
- For local Gmail delivery set `EMAIL_PROVIDER=smtp` and configure `MAIL_HOST`, `MAIL_PORT`, `MAIL_USERNAME`, `MAIL_PASSWORD` and `MAIL_FROM` with a working STARTTLS mailbox. Enable `EMAIL_ENABLED` for delivery. The Windows launcher `run-with-otp.cmd` also supports OTP-only local runs.
- Leave `PAYMENTS_ENABLED` and `S3_ENABLED` false. No accounts or credits are seeded. An authorized operator must privately provision an active, verified admin with a BCrypt password hash. Public signup supports participants and organizers.

### 2. Start MySQL and the API

For an existing MySQL server, create the database and grant the application user schema migration and data access privileges limited to this database.

```sql
CREATE DATABASE IF NOT EXISTS occasio CHARACTER SET utf8mb4;
```

Alternatively, run `docker compose up -d db` from the backend directory to initialize the local MySQL service on port 3306. Use only one MySQL instance on that port.

From the backend directory run `./mvnw spring-boot:run` on Linux or macOS, or `.\mvnw.cmd spring-boot:run` in PowerShell. Flyway applies migrations V1 through V12 automatically. Check [health](http://localhost:8080/api/actuator/health). To run both services in Compose instead, use `docker compose --profile app up --build`.

### 3. Start the frontend

In a second terminal at the repository root run

```sh
python -m http.server 5500 --bind 127.0.0.1 --directory Occasio_Frontend
```

Open [Occasio](http://127.0.0.1:5500/). Serve only the frontend directory to keep backend configuration private. No npm build is needed. Camera access requires user permission and a secure context such as localhost or HTTPS.

## API

The local base URL is `http://localhost:8080/api`. The dev profile exposes [Swagger UI](http://localhost:8080/api/swagger-ui/index.html) and [OpenAPI JSON](http://localhost:8080/api/v3/api-docs). See the [backend contract](occasio-backend/FRONTEND_API_CONTRACT.md) and [frontend API guide](Occasio_Frontend/API_DOCUMENTATION.md).

| Method and relative path | Purpose |
| --- | --- |
| POST `/auth/register`, `/auth/verify-otp` | Create and verify an account |
| POST `/auth/login`, `/auth/refresh`, `/auth/logout` | Manage a session |
| POST `/participant/bookings` | Book an approved event |
| POST `/organizer/events` | Create an event |
| POST `/admin/events/{id}/review` | Review an event |
| POST `/organizer/scan` | Validate a ticket or work pass |

Send the access token as a Bearer token on protected requests. Never place credentials in frontend files. Prices are stored in paise. Event input uses Asia/Kolkata time and the database stores timestamps in UTC.

## Deployment

Build from the repository root with `docker build -t occasio-api ./occasio-backend`. The runtime uses a non-root Java 21 process and the prod profile. Inject configuration through the hosting environment or secret manager. Set `SPRING_PROFILES_ACTIVE=prod`, database settings, security keys, email settings (see below), `FRONTEND_URL` and comma-separated `CORS_ALLOWED_ORIGINS` with exact origins including scheme and port. The server uses `PORT` or defaults to 8080. Swagger is disabled in production.

Publish only `Occasio_Frontend` on the static host. [api.js](Occasio_Frontend/assets/js/api.js) uses `http://localhost:8080/api` on loopback hosts and `https://occasio-j7f7.onrender.com/api` elsewhere.

On the Render backend service, use `occasio-backend` as the root directory and `./Dockerfile` as the Dockerfile path. Leave Docker Command empty so the image starts with the production profile. Local Compose explicitly selects development. Set the following backend environment variables and deploy the latest commit.

```dotenv
SPRING_PROFILES_ACTIVE=prod
FRONTEND_URL=https://occasio-frontend.onrender.com
CORS_ALLOWED_ORIGINS=https://occasio-frontend.onrender.com
PAYMENTS_ENABLED=false
S3_ENABLED=false
```

Spring Security trusts the primary frontend origin and any additional comma-separated origins. Use exact HTTP or HTTPS origins without paths or wildcards. From an allowed origin, a GET preflight should return 200 for both `/api/events` and `/api/auth/me`. Without a login the actual requests should return 200 and 401 respectively, both with the requesting origin in `Access-Control-Allow-Origin`.

## Verification

Run `./mvnw clean verify` in the backend directory with Docker available for Testcontainers. Alternatively set `TEST_DB_URL`, `TEST_DB_USER` and `TEST_DB_PASSWORD` for a dedicated disposable MySQL schema. Tests write records. Never point them at a production database.

| Local verification | Result |
| --- | --- |
| Java 21, Maven compile and verify, isolated MySQL | 31 passed, 0 failures, 0 errors, 0 skipped |
| Frontend syntax and API URL selection | Four application scripts passed syntax checks. Loopback and hosted URL checks passed. |
| Laptop camera and free ticket | One accepted entry recorded. Replay, invalid credentials and expired entry windows were checked in backend integration tests. |
| Deployment configuration | Compose, production YAML and CI YAML parsed. Docker image execution and hosted deployment remain unverified. |

Razorpay checkout, refunds and webhook delivery, and S3 file operations still require external verification. Use Razorpay test mode for future checkout testing.

## Transactional email on Render

Set these environment variables on the backend service. Replace both placeholders in Render only.

```dotenv
SPRING_PROFILES_ACTIVE=prod
EMAIL_ENABLED=false
EMAIL_PROVIDER=brevo
BREVO_API_KEY=<restricted transactional email key>
MAIL_FROM=<verified Brevo sender email address>
PAYMENTS_ENABLED=false
S3_ENABLED=false
```

Keep delivery disabled until the sender and secret are configured. Then set `EMAIL_ENABLED=true` and redeploy. Production defaults to Brevo. Local profiles default to SMTP. For Gmail use `MAIL_HOST=smtp.gmail.com`, `MAIL_PORT=587`, `MAIL_USERNAME` and a Gmail app password in `MAIL_PASSWORD`. Gmail uses the authenticated address.

Registration, verification resends, password recovery and queued notifications share the selected provider. Brevo must return HTTP 201 with a message ID. Acceptance does not guarantee inbox delivery. Timeouts and HTTP 429 fail submission without immediate retries or SMTP fallback. Queued notifications use the existing retry schedule. Recovery always gives a neutral acknowledgement for unknown accounts and transport failures to protect account privacy.
