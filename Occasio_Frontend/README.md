# Occasio — Production Frontend

A live API-only frontend for Occasio, an event discovery and paid event-work platform. Built with **HTML, CSS and Vanilla JavaScript**. All user-facing text is in English. There are 36 HTML pages and three role-based workspaces: Participant, Organizer and Admin.

**This package contains frontend code only.** There are no sample accounts, seeded events, simulated transactions or artificial login bypasses. Every account, event, application, booking, ticket, credit, attendance record and payment status must originate from the backend.

## 1. Run the frontend

1. Extract the ZIP and open the `Occasio_Frontend` folder in VS Code.
2. Right-click `index.html` and select **Open with Live Server** (install the extension if needed).
3. The landing page opens even when Spring Boot is not yet running. Data-dependent sections show an unavailable/empty state; login and registration show the actual forms.

No build step or npm package installation is needed. Local images and fonts are included.

## 2. Connect Spring Boot

Open `assets/js/api.js` and locate:

```javascript
const CONFIG = Object.freeze({
  baseUrl: ["localhost", "127.0.0.1", "[::1]"].includes(window.location.hostname)
      ? "http://localhost:8080/api" : "/api",
  enableCreditCheckout: true,
  paymentHosts: ["razorpay.com", "rzp.io", "checkout.razorpay.com", "pay.razorpay.com"]
});
```

1. Start MySQL. In the neighboring backend directory, use `run-with-otp.cmd` with a configured SMTP account for local registration and recovery. The default API base is `http://localhost:8080/api`. Keep backend configuration outside the static web root.
2. Set `baseUrl` to the actual REST API prefix (for example, `http://localhost:8080/api/v1` if your controllers use /api/v1). Do not include a trailing slash.
3. Compare your Swagger/OpenAPI paths and JSON DTOs against `API_DOCUMENTATION.md`. If they differ, update the centralized routes and normalizers in `assets/js/store.js`.
4. Configure backend CORS to allow the exact Live Server origin (for example, http://127.0.0.1:5500).
5. Register and verify a Participant or Organizer account through the actual backend. Admin accounts are created by the backend. Login redirects to the authenticated role's dashboard.

For deployment, serve over HTTPS. Use your deployed API URL or a same-origin reverse proxy such as `/api`. Never put DB credentials, an SMTP password, gateway secret or JWT signing key into frontend code.

## 3. Workflows

- **Public:** Enjoy and Work-Pay discovery, filtering, sorting, event/shift details, signup, login, OTP verification, password reset.
- **Participant:** Ticket categories, booking and hosted payment redirect, confirmed ticket display, work application and withdrawal, Work Pass, attendance, payment history, disputes and profile.
- **Organizer:** Event draft/edit/submission, optional ticket category editor, event management, applicant decisions, selected participants, QR scan/manual entry, worker payment reporting, event credit purchase and ledger, profile.
- **Admin:** Role-protected sign-in, users, organizer review, event approval, booking/application oversight, payment/dispute oversight, credit ledger and audit log.

The backend must enforce all role and resource ownership rules. Frontend navigation guards are not substitutes for server authorization. An unsupported camera browser can use the manual code input and reason.

## 4. Real payment and ticket behavior

- A booking creates an order by calling the backend. A trusted HTTPS hosted payment URL is opened only if the server returns it.
- Ticket data comes from the server; pending/used/cancelled bookings cannot reveal active credentials. An individual ticket list is supported for multi-ticket bookings.
- The organizer credit purchase calls the real purchase endpoint. The credit balance is read back from the backend, never incremented in JavaScript. Disable `enableCreditCheckout` if the backend has not yet enabled payments.
- Work-Pay payment status is organizer-reported direct payment; Occasio does not hold worker payout money.
- Server-side policies, verified Razorpay payment/webhooks, idempotency, QR validity and inventory transactions must be implemented before live launch. Unapproved fees, refund and attendance rules are not invented by the frontend.

## 5. File layout

- `index.html`, `login.html`, `register.html`, `404.html`
- `participant/`, `organizer/`, `admin/`
- `assets/css/base.css`, `assets/css/style.css` — shared design and responsive layouts
- `assets/js/api.js` — base URL, HTTP client, session token, errors, trusted checkout URLs
- `assets/js/store.js` — API endpoints, JSON normalization and actions
- `assets/js/app.js` — UI and interactions
- `assets/fonts/`, `assets/images/` — self-contained design assets
- `API_DOCUMENTATION.md` — integration contract
- `TEST_REPORT.md` — verification scope and results

## 6. Release readiness

This package was built for the supplied product specification. The actual Spring Boot repository and its live OpenAPI output have not been supplied for integration, so exact endpoint/DTO compatibility is not guaranteed. The frontend was tested against a temporary controlled API contract fixture that is **not included in the application package**. Real OTP delivery, MySQL transactions, Razorpay payment verification and hardware scans must be tested against your completed backend. Publish approved terms, privacy and cancellation policies before opening the platform to real users.
