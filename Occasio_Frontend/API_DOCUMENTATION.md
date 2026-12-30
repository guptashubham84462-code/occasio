# Occasio API contract (frontend to Spring Boot)

This is what the frontend sends and expects. This is the inherited frontend contract, not a verified description of your actual Spring Boot implementation. Compare it against Swagger before live integration.

## Local integration

This client sends a bearer access token, rotates the refresh token through POST /auth/refresh on session expiry and clears both tokens on logout. Both tokens are scoped to browser session storage. A profile email change requires verification again. Registration may return HTTP 503 with EMAIL_DISABLED or EMAIL_DELIVERY_FAILED. Only those recognized delivery errors are shown with specific guidance.

Authenticated GET /capabilities reports whether payments are enabled. Booking and credit checkout retries send Idempotency-Key. Work payment reporting requires a transaction reference. Withdrawn applications cannot be resubmitted.

## 1. Configure the real API

1. In `assets/js/api.js`, set `CONFIG.baseUrl` to the verified Spring Boot API prefix (default `http://localhost:8080/api`).
2. Every path below is added to the base URL. For example, `/events` resolves to `http://localhost:8080/api/events`.
3. If the base URL is not configured or cannot be reached, the frontend shows an error/unavailable state. It never creates synthetic data or opens private workspaces without authentication.
4. Compare DTO names and controller routes with actual Swagger/OpenAPI. Changes belong in `assets/js/store.js` or the backend, not repeated throughout HTML pages.

## 2. Conventions

| Topic | Rule |
|---|---|
| Format | JSON in and out, `Content-Type: application/json` |
| Ids | Numbers (Long) or strings. The frontend never does arithmetic on them |
| Dates | `yyyy-MM-dd`, a calendar date in India time (Asia/Kolkata) |
| Times | `HH:mm` or `HH:mm:ss` |
| Date-times | ISO 8601, for example `2027-01-18T16:05:00Z` (check-in, check-out, logs) |
| Enums | `UPPER_SNAKE_CASE`, for example `PENDING_APPROVAL`. The page shows them as "Pending Approval" |
| Lists | A plain array, or a Spring `Page` (the frontend reads `content`) |
| Success | `200`, `201` or `204`. An optional `{ "message": "..." }` is shown as the confirmation |
| Errors | `{ "message": "...", "code": "OPTIONAL_CODE", "errors": { "field": "text" } }` |

Error status codes the frontend understands: `400` and `422` (bad input), `401` (not signed in), `403` (not allowed),
`404`, `409` (conflict, for example already applied), `429`. For `5xx` the frontend always shows a generic message,
so server internals are never shown to users.

Special code: login must answer `403` with `"code": "EMAIL_NOT_VERIFIED"` for an account that has not entered its OTP.
The frontend then opens the code dialog.

## 3. Sign-in: cookie or token

Pick one. Both work with no frontend change.

- **HttpOnly cookie (recommended).** Login sets the cookie. Every request already sends cookies (`credentials: include`).
- **Bearer token.** If the login or verify-otp response contains `"token"`, the frontend stores it in sessionStorage (not persistent localStorage) and sends
  `Authorization: Bearer <token>`. It is removed on sign out and on a 401.

After login the frontend calls `GET /auth/me`. If that fails, it shows:
"Signed in, but the browser did not keep the session. Check the backend CORS and cookie settings."
That message means a CORS or cookie problem, not a password problem.

### CORS (needed when the frontend runs on another port, such as Live Server on 5500)

```java
@Bean
CorsConfigurationSource corsConfigurationSource() {
    CorsConfiguration c = new CorsConfiguration();
    c.setAllowedOrigins(List.of("http://127.0.0.1:5500", "http://localhost:5500")); // exact origins, never "*"
    c.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
    c.setAllowedHeaders(List.of("Content-Type", "Authorization", "Accept"));
    c.setAllowCredentials(true);  // required for cookies
    UrlBasedCorsConfigurationSource s = new UrlBasedCorsConfigurationSource();
    s.registerCorsConfiguration("/**", c);
    return s;
}
```

Enable it with `http.cors(Customizer.withDefaults())`. Cookie settings: `HttpOnly`, `SameSite=Lax` for localhost,
`Secure` in production. Return `401` (not a redirect to a login page) for missing sessions.

### Error body (Spring)

```java
@RestControllerAdvice
class ApiErrors {
  @ExceptionHandler(MethodArgumentNotValidException.class)
  ResponseEntity<Map<String,Object>> invalid(MethodArgumentNotValidException e) {
    Map<String,String> f = new LinkedHashMap<>();
    e.getBindingResult().getFieldErrors().forEach(x -> f.put(x.getField(), x.getDefaultMessage()));
    return ResponseEntity.badRequest().body(Map.of("message", "Please check the details you entered.", "errors", f));
  }
}
```

## 4. Shapes used in responses

**Event** (every list that mentions an event can embed one as `event`):

```json
{ "id": 1, "type": "ENJOY", "title": "The Indie Music Evening", "category": "Music",
  "date": "2027-01-18", "time": "18:00:00", "venue": "Bandra Amphitheatre", "city": "Mumbai",
  "price": 799, "capacity": 200, "booked": 64, "seatsLeft": 136, "hours": null,
  "status": "APPROVED", "note": "", "description": "...", "imageUrl": null, "organizerName": "Aarav Events" }
```

`type` is `ENJOY` or `WORK`. `hours` is for `WORK`. `category` is for `ENJOY`.
**`seatsLeft` is required** (for WORK it is positions left). The browser cannot work it out from its own records.
Event `status`: `DRAFT`, `PENDING_APPROVAL`, `APPROVED`, `REJECTED`, `CANCELLED`.

**Records that point to an event or a person must include** `event` (the Event above, or at least `eventId`)
and `participantName`. Without them the pages cannot show titles and names.

## 5. Endpoints

### Public and sign-in

| Method and path | Body | Response |
|---|---|---|
| `GET /events` | none, no sign-in | Upcoming `APPROVED` events only (Event[]) |
| `POST /auth/register` | `{name, email, phone, password, role}` where role is `PARTICIPANT` or `ORGANIZER` | `201 {message}`. Send an OTP email. Never allow `ADMIN` here |
| `POST /auth/verify-otp` | `{email, otp}` | `200`. Sign the user in (cookie or `token`) |
| `POST /auth/resend-otp` | `{email}` | `200 {message}` |
| `POST /auth/login` | `{email, password}` | `200` and cookie or `{token}`. `403 EMAIL_NOT_VERIFIED` if not verified |
| `POST /auth/admin/login` | `{email, password}` | Same, for `ADMIN` accounts only. Admins are created privately |
| `POST /auth/logout` | `{}` | `204` |
| `GET /auth/me` | none | `{id, name, email, role, organizerName?, verificationStatus?}`, or `401`. `role` is `PARTICIPANT`, `ORGANIZER` or `ADMIN` |
| `POST /auth/forgot-password` | `{email}` | `200 {message}`. Same answer whether or not the email exists |
| `POST /auth/reset-password` | `{email, otp, newPassword}` | `200 {message}` |
| `GET /notifications` | none | `[{id, text, read, createdAt}]` for the signed-in user (optional: the page works without it) |
| `POST /notifications/read` | `{}` | `204` |

### Participant (role `PARTICIPANT`, sees only own records)

| Method and path | Body | Response |
|---|---|---|
| `GET /participant/bookings` | | `[{id, event, quantity, total, status, code, used, qrImage?}]` |
| `POST /participant/bookings` | `{eventId, quantity}` (1 to 6) | `{message?, paymentUrl?}`. If `paymentUrl` is returned the browser opens it next |
| `GET /participant/applications` | | `[{id, event, skills, status, appliedOn}]` |
| `POST /participant/applications` | `{eventId, skills}` | `{message?}` |
| `POST /participant/applications/{id}/withdraw` | `{}` | `{message?}` |
| `GET /participant/attendance` | | `[{applicationId, event, code, status, checkInAt, checkOutAt, qrImage?}]` |
| `GET /participant/payments` | | `[{applicationId, event, amount, status, reference}]` |
| `GET /participant/complaints` | | `[{id, applicationId, event, text, status, resolution}]` |
| `POST /participant/payments/{applicationId}/complaints` | `{text}` | `{message?}` |
| `GET /participant/profile` | | `{name, email, phone, upiId}` |
| `PUT /participant/profile` | `{email, phone, upiId}` | `{message?}` |

Booking `status`: `CONFIRMED`, `PENDING_PAYMENT`, `CANCELLED`. Application: `PENDING`, `ACCEPTED`, `REJECTED`, `WITHDRAWN`.
Attendance: `NOT_CHECKED_IN`, `CHECKED_IN`, `COMPLETED`, `ABSENT`. Payment: `PENDING`, `PAID`, `DISPUTED`, `CANCELLED`.
`qrImage` is an image URL or a `data:image/...` URI of the QR for `code`. Without it the page shows the code only.

### Organizer (role `ORGANIZER`, sees only own events)

| Method and path | Body | Response |
|---|---|---|
| `GET /organizer/events` | | Event[] (own, including drafts) |
| `POST /organizer/events` | `{type, title, category?, date, time, hours?, venue, city, capacity, price, description}` | The saved Event with its `id` |
| `PUT /organizer/events/{id}` | same body | Event. Only `DRAFT` or `REJECTED` can be edited |
| `POST /organizer/events/{id}/submit` | `{}` | `{message?}` |
| `POST /organizer/events/{id}/cancel` | `{reason}` | `{message?}` |
| `GET /organizer/applications` | | `[{id, event, participantName, skills, status, appliedOn, phone?}]`. Send `phone` only when `ACCEPTED` |
| `POST /organizer/applications/{id}/decision` | `{decision}` `ACCEPTED` or `REJECTED` | `{message?}`. Accepting creates the Work Pass and the payment record |
| `GET /organizer/attendance` | | `[{applicationId, event, participantName, code, status, checkInAt, checkOutAt}]` |
| `GET /organizer/scan-log` | | `[{time, text}]` newest first |
| `POST /organizer/scan` | `{code, manualReason}` | `{message}`. One endpoint for tickets and Work Passes (see rules) |
| `GET /organizer/payments` | | `[{applicationId, event, participantName, amount, status, reference, payTo, checkedOut}]` |
| `POST /organizer/payments/{applicationId}/mark-paid` | `{reference}` | `{message?}` |
| `GET /organizer/credits` | | `{balance, ledger: [{date, description, change}]}` |
| `GET /organizer/profile`, `PUT /organizer/profile` | `{email, phone, upiId}` | as participant |

`payTo` is the participant's UPI id or phone. Share it only for an `ACCEPTED` application of this organizer's event.
`checkedOut` is true when attendance is `COMPLETED` (the "Mark paid" button depends on it).

### Admin (role `ADMIN`)

| Method and path | Body | Response |
|---|---|---|
| `GET /admin/users` | | `[{id, name, role, status}]` |
| `POST /admin/users/{id}/status` | `{status}` `ACTIVE` or `SUSPENDED` | `{message?}` |
| `GET /admin/organizers` | | `[{id, name, contact, status, note}]` status `PENDING`, `VERIFIED`, `REJECTED` |
| `POST /admin/organizers/{id}/verification` | `{decision, note}` `VERIFIED` or `REJECTED` | `{message?}` |
| `GET /admin/events` | | Event[] (all organizers) |
| `POST /admin/events/{id}/review` | `{decision, note}` `APPROVED` or `REJECTED` | `{message?}` |
| `GET /admin/bookings` | | like participant bookings, with `participantName` |
| `GET /admin/applications` | | `[{id, event, participantName, skills, status, appliedOn}]` |
| `GET /admin/payments` | | `[{applicationId, event, participantName, organizerName, amount, status, reference}]` |
| `GET /admin/complaints` | | `[{id, applicationId, event, participantName, text, status, resolution, attendanceStatus, paymentReference}]` |
| `POST /admin/complaints/{id}/resolve` | `{outcome, note}` `PENDING`, `PAID` or `CANCELLED` | `{message?}` |
| `GET /admin/credits` | | `[{organizerName, date, description, change}]` |
| `GET /admin/audit-log` | | `[{time, text}]` newest first |

## 6. Rules the backend must enforce

The frontend checks these only to help users. Anyone can edit browser code, so the server must check them again.

1. Every `/participant`, `/organizer` and `/admin` call needs a signed-in user of that role (`401`, `403`).
2. Each user sees only own records. An organizer touches only own events, applicants, passes and payments.
3. Book: event `APPROVED`, date not past, quantity 1 to 6, seats left, account not `SUSPENDED`.
4. Apply: event `APPROVED`, date not past, positions left, no second active application for the same event.
5. Event submit: organizer `VERIFIED`, future date, a free credit (each event waiting for approval reserves one).
   A credit is used only on approval. A rejected event costs nothing.
6. Only `DRAFT` or `REJECTED` events can be edited. Only `APPROVED` or `PENDING_APPROVAL` can be cancelled.
   Cancelling invalidates tickets and cancels unpaid payments of people who did not check in.
7. Scan: a ticket works once. A Work Pass first scan is check-in, second is check-out, then it is `COMPLETED`.
   Reject passes and tickets of another organizer, cancelled events and unknown codes. Also enforce the approved check-in/check-out windows on the server. Write every scan, accepted or rejected, to the scan log.
8. Mark paid: only after `COMPLETED`, only when `PENDING`. It is "organizer-reported": Occasio does not hold money.
9. Complaint: one open complaint per payment. It sets the payment to `DISPUTED`. Resolving applies the chosen outcome.
10. Admin approval: reject needs a note. Keep an audit entry for every admin decision.
11. Passwords hashed (BCrypt). OTP expires in minutes, limited attempts, rate limit login and OTP endpoints.
12. Never ask for or store UPI PIN, card or OTP of other services. The UPI id is shown only to the paying organizer.
13. Return `seatsLeft` and a server-generated opaque-token QR (`qrImage`) from the server. A QR must not be guessable.
14. Do not trust `eventId`, `applicationId` or ids in bodies. Check ownership every time.

## 7. Test in this order (Postman)

1. `POST /auth/register`, then `POST /auth/verify-otp`, then `GET /auth/me`.
2. `GET /events`.
3. Participant: book, apply, `GET /participant/*`.
4. Organizer: create event, submit, then admin review, then `GET /events` shows it.
5. Organizer: accept an applicant, scan twice, mark paid.
6. Participant complaint, then admin resolve.
7. Try each call with the wrong role and with no sign-in. Expect `403` and `401`.

Because each page loads only the lists it draws, you can build and test one feature at a time.
Only the pages that use a missing endpoint show "Could not load data".


## 8. Refined frontend integration additions

- Event DTOs may include `ticketCategories: [{id, name, price, seatsLeft}]`. When present, the booking form includes the selected `ticketCategoryId` in the request. Older events without categories retain a general-admission booking form; enable live ticket categories only when validated with the real backend. Server determines all prices, inventory, per-order limits and final totals.
- Booking order response can contain `paymentUrl`. Only HTTPS URLs with exact configured hostnames are allowed. No client success message creates a ticket; the UI then obtains status from the server via My Tickets. An unknown or missing checkout URL must be investigated via the booking status before retrying. For a gateway order/signature SDK flow instead of hosted checkout, implement the matching backend order/verification contract and frontend checkout adapter before enabling live payments.
- Optional `POST /organizer/credits/purchases` accepts an empty JSON object for the one approved ₹100/3-credit pack; returns a server-created `paymentUrl`. It can be disabled through `CONFIG.enableCreditCheckout`. The server must reject requests until verified gateway checkout and product policies are enabled. Only a verified idempotent backend payment transaction may grant live credits.
- Both `token` and `accessToken` are accepted from login/verify-OTP. If using HttpOnly cookie authentication, implement CSRF defense appropriate to your deployment and secure refresh rotation; bearer tokens in sessionStorage are a compatibility mechanism, not a guarantee against XSS.
- Only known user roles are accepted by the client. Server remains responsible for all role and resource ownership checks. No access token is persisted in localStorage by this release.
- QR images are accepted as HTTPS/HTTP image URLs (HTTPS required when the site uses HTTPS), relative URLs or raster data URIs. Ticket codes and QR images are suppressed for pending, failed, cancelled or used bookings. Work Pass images are suppressed for completed/absent passes. The actual backend must issue distinct opaque ticket credentials and reject replays. The frontend now supports a nested `tickets` array on each booking; otherwise it shows only a server-issued single-ticket credential for quantity 1. Map a separate tickets API if your backend returns separate records.
- The camera UI simply decodes a QR and fills the existing scan form. It does not approve attendance locally. BarcodeDetector is optional; manual entry remains available.
- This static frontend uses the legacy paths in section 5. Your specification's /api/v1 endpoint groups are examples; configure the actual base path and reconcile route/DTO differences here and in store.js.
- Before enabling production checkout, require approved commercial policies from the product owner, backend idempotency, payment amount and webhook verification, per-ticket QR issuance, and verified end-to-end tests. Use only owner-approved policies.


## 9. Organizer ticket categories and event images

The event create/edit form uses the existing organizer-event endpoint and supports optional `ticketCategories` and `imageUrl`. The category array is supplied only if the organizer creates categories or edits/removes existing categories. Example:

```json
{
  "type": "ENJOY",
  "title": "Your event title",
  "category": "Music",
  "date": "YYYY-MM-DD",
  "time": "18:00",
  "venue": "Event venue",
  "city": "Mumbai",
  "capacity": 30,
  "price": 500,
  "description": "Event details",
  "imageUrl": "https://your-event-image-host/path.jpg",
  "ticketCategories": [
    { "name": "General", "price": 500, "capacity": 20 },
    { "name": "VIP", "price": 1200, "capacity": 10 }
  ]
}
```

The backend owns final inventory/price calculations. Include `id` for existing categories on edit and provide category `capacity` and `seatsLeft` in event responses. Confirm whether the backend expects nested ticket categories or separate category routes. Organizer verification proof and image uploads depend on the backend's approved private file-upload contract; image URLs are supported by this frontend, not fake uploads.

For bookings, `tickets: [{id, status, used, code, qrImage}]` is the supported individual ticket shape; only active, server-issued credentials in a confirmed booking are shown.

The browser requires an explanation for manually typed scan codes; camera-scanned codes are passed to the same server scanner action. The backend enforces the actual scanning and attendance policy.
