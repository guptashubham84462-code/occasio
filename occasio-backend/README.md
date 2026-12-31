# Occasio backend

Java 21 Spring Boot API for Enjoy and Work-Pay events. The API contract is in [FRONTEND_API_CONTRACT.md](FRONTEND_API_CONTRACT.md).

## Stack

- Java 21; Maven 3.9.12 via official script-only wrapper; Spring Boot 3.5.16 (Spring Boot 3 family).
- Spring MVC, Spring Security, Spring Data JPA, Bean Validation, JWT, Spring Mail, Thymeleaf, Actuator.
- MySQL 8.4, Flyway SQL migrations.
- Razorpay Java SDK; ZXing QR; AWS SDK for Java v2 (S3 only).
- Springdoc OpenAPI, JUnit 5, Mockito, Spring Security Test, MySQL Testcontainers.
- Docker, Compose database service, GitHub Actions CI.

See `pom.xml` for exact pinned versions. Spring Boot manages compatible versions for the starter stack. Verify security advisories and update dependencies before production deployment.

## 1. Open the project (Windows or macOS/Linux)

1. Extract the ZIP.
2. In IntelliJ IDEA select **File Ã¢â€ â€™ Open** and choose the folder containing `pom.xml`. Import it as a Maven project.
3. Select JDK 21 as Project SDK and Maven runner JDK.
4. Allow Maven synchronization. Internet access to Maven Central is required for initial downloads.
5. On Windows PowerShell, run:

   ```powershell
   .\mvnw.cmd -v
   .\mvnw.cmd -B -ntp clean test
   ```

   On macOS/Linux:

   ```bash
   chmod +x mvnw
   ./mvnw -v
   ./mvnw -B -ntp clean test
   ```

Integration tests start MySQL 8.4 with Testcontainers when no test connection is configured. For local MySQL, set TEST_DB_URL, TEST_DB_USER and TEST_DB_PASSWORD to a dedicated disposable test schema. Tests write records and retain them on external MySQL. Never point tests at application data. Run Maven verify to include executable packaging.

## 2. Configure local MySQL and secrets

Copy `.env.example` to `.env`; never commit the resulting file. Set a strong database password, independent JWT signing secret, OTP pepper and QR encryption key. Example secure random generation in Windows PowerShell (run three times, independently):

```powershell
$bytes = New-Object byte[] 32
$rng = [System.Security.Cryptography.RandomNumberGenerator]::Create()
$rng.GetBytes($bytes)
[Convert]::ToBase64String($bytes)
$rng.Dispose()
```

On macOS/Linux: `openssl rand -base64 32`.

Set the three independent outputs as `JWT_SECRET_BASE64`, `OTP_PEPPER` and `QR_ENCRYPTION_KEY_BASE64`. These are separate secrets with different purposes. Keep the production keys in a secret store and plan rotation. The `dev` profile reads the local `.env` as Java properties; use plain unquoted values or IDE/OS environment variables. The `prod` profile must receive real secrets via environment variables, not a committed file.

Option A: use existing local MySQL. Create an empty `occasio` schema and a dedicated local database account with privileges on that schema. Set `DB_URL`, `DB_USER` and `DB_PASSWORD`.

Option B: use Docker Desktop:

```powershell
docker compose up -d db
```

Set both `DB_PASSWORD` and `MYSQL_ROOT_PASSWORD` first, and use distinct values. The local Compose DB listens only on loopback. It uses a data volume that persists between restarts. Do not run both local servers on port 3306.

Enable EMAIL_ENABLED with a configured provider (see below) for registration, verification and recovery. Without email delivery, registration rolls back. Tests capture outgoing mail in the test context. S3_ENABLED requires a private bucket and AWS SDK credentials. Use a bucket with public access blocked and least-privilege permissions. Keep PAYMENTS_ENABLED off until gateway configuration, commercial policies and end-to-end checkout are verified.

### Local registration with email verification

Run `run-with-otp.cmd` from this folder on Windows, or supply `--app.email.otp-enabled=true --spring.mail.test-connection=true --server.address=127.0.0.1` as Spring Boot program arguments when starting the JAR. Stop any existing process on the same port first. For smtp.gmail.com the sender is the authenticated mailbox. Other SMTP services use MAIL_FROM when specified. This tests SMTP authentication at startup and enables verification and recovery emails for this run only. It leaves the separate notification setting unchanged. Without this override, OTP delivery follows EMAIL_ENABLED. An explicit false setting prevents registration when OTP delivery is unavailable.

Serve the frontend directory alone on port 5500. Avoid serving the parent directory containing the backend configuration. Development live reload can interrupt OTP entry when files outside the frontend change.

## 3. Database and identity

Flyway runs V1 through V12 on startup. V12 introduces hosted checkout URLs and enforces one payment per booking or credit purchase and one full refund per payment. Hibernate validates the schema. Store money as integer paise and timestamps in UTC. Event dates and times are interpreted in Asia/Kolkata.

The servlet context is /api. Login and OTP verification return a bearer token and refreshToken. Send the token in the Authorization header. POST /auth/refresh with a refreshToken rotates both tokens. Logout revokes the session family. A reused refresh token revokes the family. Changing email requires another OTP and signs out current sessions. Admin accounts require private provisioning with an active, verified user and BCrypt password. No accounts or credits are seeded.

The IP and account rate limits apply per application instance. Configure shared rate limiting at the gateway before scaling. Configure trusted proxy handling when deploying behind a proxy.

## 4. Checkout and attendance

Send a stable Idempotency-Key header on retries of POST /participant/bookings and POST /organizer/credits/purchases. A request without a key gets a new server key and is treated as a new order. Prices, quantities and availability come from the database. The default credit pack is three credits for INR 100. Submitting holds a credit. Approval consumes it and rejection releases it.

The Razorpay REST adapter creates hosted [Payment Links](https://razorpay.com/docs/api/payments/payment-links/create-standard/) and expects HTTPS checkout on rzp.io. Configure [signed webhook delivery](https://razorpay.com/docs/webhooks/validate-test/) for payment_link events at /api/payments/webhook. The gateway_order_id column stores the link ID. Reconciliation checks the link and captured payment with Razorpay. Reservations expire after 15 minutes by default. Links expire after 17 minutes. Late captures and confirmed paid bookings cancelled by the organizer are queued for [full refunds](https://razorpay.com/docs/api/refunds/create-normal/) with a stable refund idempotency key. Review failed refunds at GET /admin/refunds. No funds are transferred for worker payment reports.

Review the following defaults before deployment. Windows are stored when the event is saved. Use app.windows properties in minutes.

| Property | Default |
|---|---:|
| entry-early-minutes | 120 |
| entry-late-minutes | 240 |
| check-in-early-minutes | 60 |
| check-in-late-minutes | 30 |
| check-out-late-minutes | 120 |

Check-in closes by shift end. Checkout opens at shift end. Participants receive active QR credentials. Organizer attendance lists omit usable pass secrets. Scans of cancelled events fail. Only pending applications can be withdrawn. Each participant has one application per event.

## 5. Frontend and deployment

Use http://localhost:8080/api as the local frontend base. The dev profile exposes /swagger-ui/index.html and /v3/api-docs under that base. Health is available at /actuator/health. Production disables Swagger. Configure exact CORS origins.

Organizer registration opens a verification submission. Optional supporting documents use multipart POST /organizer/files followed by POST /organizer/verification with fileIds. Admins can view the submission at GET /admin/organizers/{id}/verification. File owners and authorized reviewers can request a three-minute signed download at GET /files/{id}.

Run Maven verify with JDK 21 and start the packaged JAR using the prod profile with injected secrets for deployment. Use HTTPS and separate database privileges. The default development profile reads the optional .env file.

## Configuration references

- Spring Boot 3.5: https://docs.spring.io/spring-boot/3.5/index.html
- Springdoc compatibility: https://springdoc.org/v2/faq.html
- JJWT: https://github.com/jwtk/jjwt
- Razorpay Java SDK: https://github.com/razorpay/razorpay-java
- AWS SDK Maven setup: https://docs.aws.amazon.com/sdk-for-java/latest/developer-guide/setup-project-maven.html
- Apache Maven Wrapper: https://maven.apache.org/tools/wrapper/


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
