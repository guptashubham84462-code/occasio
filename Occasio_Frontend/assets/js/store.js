/* Live data layer. All records and mutations are supplied by the Spring Boot API. */
window.Store = (() => {
  const API = window.OccasioAPI;
  const PUBLIC_PAGES = ["enjoy-events", "work-events", "event-details", "job-details"];   // participant pages with no sign-in needed

  /* ---------- Helpers shared by both modes ---------- */
  const same = (a, b) => String(a) === String(b);

  const today = () => new Intl.DateTimeFormat("sv-SE", { timeZone: "Asia/Kolkata" }).format(new Date());
  const fail = message => { throw new Error(message); };
  const blank = () => ({ events: [], bookings: [], applications: [], attendance: [], payments: [], complaints: [], organizers: [], users: [], ledger: [], balance: 0, profile: {}, log: [], scanLog: [], notices: [] });

  let checkout = false;
  let data = blank(), session = null, context = {}, paymentUrl = "", connectionError = "", eventsError = "";
  const event = id => data.events.find(e => same(e.id, id));
  const app = id => data.applications.find(a => same(a.id, id));
  const credits = () => data.balance;
  const seats = e => e.ticketCategories?.length ? e.ticketCategories.reduce((n,c)=>n+Math.max(0,Number(c.seatsLeft)||0),0) : e.seatsLeft ?? 0;
  const attendanceStatus = t => t.status || "Unknown";
  const scanLog = () => data.scanLog;
  const verification = () => label(session?.verification) || "Pending";

  /* ======================= API MODE ======================= */
  const list = p => Array.isArray(p) ? p : Array.isArray(p?.content) ? p.content : [];   // plain array or Spring Page
  const lower = s => String(s ?? "").toLowerCase();
  const label = s => lower(s).split(/[_\s]+/).filter(Boolean).map(w => w[0].toUpperCase() + w.slice(1)).join(" ");   // PENDING_APPROVAL -> Pending Approval
  const d10 = s => String(s ?? "").slice(0, 10);
  const hm = s => String(s ?? "").slice(0, 5);
  const stamp = iso => { if (!iso) return ""; const t = new Date(iso); return isNaN(t) ? String(iso) : t.toLocaleString("en-IN", { day: "numeric", month: "short", hour: "numeric", minute: "2-digit" }); };
  const enc = encodeURIComponent, idv = v => /^\d+$/.test(String(v)) && Number.isSafeInteger(Number(v)) ? Number(v) : v;
  const ART = { Music: "music", Conference: "tech", Workshop: "art", Festival: "food", Exhibition: "art", "College event": "tech" };

  /* Turns backend JSON into the shape the pages draw. If a backend field name differs, change it here only. */
  const norm = {
    user: u => ({ id: u.id, role: lower(u.role).replace(/^role_/,""), name: u.name, email: u.email, org: u.organizerName || u.name, verification: u.verificationStatus }),
    event: x => {
      const type = ["work","work_pay","work-pay","work_pay_event"].includes(lower(x.type)) ? "work" : ["enjoy","enjoy_event"].includes(lower(x.type)) ? "enjoy" : "unknown";
      return { id: x.id, type, title: x.title ?? "", category: type === "work" ? "Event work" : x.category || "Other", date: d10(x.date), time: hm(x.time),
        venue: x.venue ?? "", city: x.city ?? "", price: Number(x.price ?? 0), capacity: Number(x.capacity ?? 0), booked: Number(x.booked ?? 0), seatsLeft: Number.isFinite(Number(x.seatsLeft)) && x.seatsLeft != null ? Math.max(0,Number(x.seatsLeft)) : 0,
        ticketCategories: list(x.ticketCategories).filter(c => c.id != null && c.price != null).map(c => ({id:c.id,name:c.name || "Ticket",price:Math.max(0,Number(c.price)||0),capacity: c.capacity == null ? null : Math.max(0,Number(c.capacity)||0),seatsLeft:Math.max(0,Number(c.seatsLeft)||0)})),
        hours: x.hours ?? null, status: label(x.status || "UNKNOWN"), note: x.note || "", description: x.description || "", image: x.imageUrl || "",
        organizer: x.organizerName || "", tone: type === "work" ? (parseInt(String(x.id).replace(/\D/g, ""), 10) % 2 ? "crew" : "desk") : ART[x.category] || "music" };
    },
    booking: x => ({ id: x.id, eventId: x.eventId ?? x.event?.id, name: x.participantName || "", qty: Number(x.quantity ?? 1), category: x.ticketCategoryName || x.categoryName || "", total: Number(x.total ?? 0), status: label(x.status), code: x.code || x.ticketCode || "", used: Boolean(x.used), qr: x.qrImage || "", tickets: list(x.tickets).map(t => ({id:t.id,status:label(t.status),used:Boolean(t.used),code:t.code || t.ticketCode || "",qr:t.qrImage || ""})) }),
    application: x => ({ id: x.id, eventId: x.eventId ?? x.event?.id, name: x.participantName || "", skills: x.skills || "", status: label(x.status), date: d10(x.appliedOn), phone: x.phone || "" }),
    pass: x => ({ appId: x.applicationId, code: x.code || "", status: label(x.status), in: stamp(x.checkInAt), out: stamp(x.checkOutAt), qr: x.qrImage || "" }),
    payment: x => ({ appId: x.applicationId, amount: Number(x.amount ?? 0), status: label(x.status), ref: x.reference || "", payTo: x.payTo || "", checkedOut: x.checkedOut }),
    complaint: x => ({ id: x.id, appId: x.applicationId, text: x.text || "", status: label(x.status), resolution: x.resolution || "", attendanceStatus: x.attendanceStatus ? label(x.attendanceStatus) : "", reference: x.paymentReference || "" }),
    organizer: x => ({ id: x.id, name: x.name, contact: x.contact || x.email || "", status: label(x.status), note: x.note || "" }),
    account: x => ({ id: x.id, name: x.name, role: label(x.role), status: label(x.status) }),
    ledger: x => ({ date: d10(x.date), text: x.description || x.text || "", change: Number(x.change ?? 0), organizer: x.organizerName || "" }),
    log: x => ({ time: stamp(x.time), text: x.text || "" })
  };

  const RES = {
    participant: { bookings: "/participant/bookings", applications: "/participant/applications", attendance: "/participant/attendance", payments: "/participant/payments", complaints: "/participant/complaints", profile: "/participant/profile" },
    organizer: { events: "/organizer/events", applications: "/organizer/applications", attendance: "/organizer/attendance", scanLog: "/organizer/scan-log", payments: "/organizer/payments", credits: "/organizer/credits", profile: "/organizer/profile" },
    admin: { overview: "/admin/overview", users: "/admin/users", organizers: "/admin/organizers", events: "/admin/events", bookings: "/admin/bookings", applications: "/admin/applications", payments: "/admin/payments", complaints: "/admin/complaints", credits: "/admin/credits", auditLog: "/admin/audit-log" }
  };
  /* A page loads only the lists it draws, so a missing backend endpoint breaks only the page that needs it. */
  const NEEDS = {
    participant: { dashboard: ["bookings", "applications", "payments"], "my-tickets": ["bookings"], "my-applications": ["applications"], "work-pass": ["applications", "attendance"], "my-attendance": ["attendance"], "payment-history": ["payments", "complaints"], profile: ["profile"], "job-details": ["applications"] },
    organizer: { dashboard: ["events", "applications", "credits"], "create-event": ["events", "credits"], "my-events": ["events"], "event-details": ["events"], applications: ["events", "applications"], "selected-participants": ["events", "applications", "attendance"], attendance: ["events", "applications", "attendance", "scanLog"], payments: ["events", "applications", "payments"], subscription: ["credits"], profile: ["profile"] },
    admin: { dashboard: ["overview"], users: ["users"], organizers: ["organizers"], "event-approvals": ["events"], bookings: ["bookings"], "work-applications": ["applications"], payments: ["payments"], complaints: ["complaints"], subscriptions: ["credits"] }
  };

  function build(got, role) {
    const d = blank(), L = n => list(got[n]);
    const addEvent = (x, extra = {}, replace = false) => {
      const e = { ...norm.event(x), ...extra }, at = d.events.findIndex(o => same(o.id, e.id));
      if (at < 0) d.events.push(e); else if (replace) d.events[at] = e;
    };
    // Every record names its event. A missing one gets a placeholder so a page can never crash on it.
    const embed = x => {
      if (x.event) addEvent(x.event);
      const id = x.eventId ?? x.event?.id;
      if (!d.events.some(e => same(e.id, id))) d.events.push({ ...norm.event({ id, title: `Event #${id}`, status: "UNKNOWN" }), date: "" });
    };
    const stub = x => {   // pages look up the application behind a pass, payment or complaint
      if (x.applicationId != null && !d.applications.some(a => same(a.id, x.applicationId)))
        d.applications.push({ id: x.applicationId, eventId: x.eventId ?? x.event?.id, name: x.participantName || "", skills: "", status: label(x.applicationStatus || "UNKNOWN"), date: "", phone: "" });
    };
    L("events").forEach(x => addEvent(x, role === "organizer" ? { mine: true } : {}, true));
    L("publicEvents").forEach(x => addEvent(x));
    L("bookings").forEach(x => { embed(x); d.bookings.push(norm.booking(x)); });
    L("applications").forEach(x => { embed(x); d.applications.push(norm.application(x)); });
    L("attendance").forEach(x => { embed(x); stub(x); d.attendance.push(norm.pass(x)); });
    L("payments").forEach(x => { embed(x); stub(x); d.payments.push(norm.payment(x)); });
    L("complaints").forEach(x => { embed(x); stub(x); d.complaints.push(norm.complaint(x)); });
    d.users = L("users").map(norm.account); d.organizers = L("organizers").map(norm.organizer);
    d.overview = got.overview;
    d.log = list(got.overview?.auditLog ?? got.auditLog).map(norm.log); d.scanLog = L("scanLog").map(norm.log);
    const c = got.credits;
    if (role === "organizer") { d.balance = Number(c?.balance ?? 0); d.ledger = list(c?.ledger).map(norm.ledger); } else d.ledger = list(c).map(norm.ledger);
    if (got.profile) d.profile[role] = { name: got.profile.name || "", email: got.profile.email || "", phone: got.profile.phone || "", upi: got.profile.upiId || "" };
    d.notices = list(got.notices).map(n => ({ role, id: n.id, text: n.text || n.message || "", read: Boolean(n.read) }));
    return d;
  }

  async function fetchSession() {
    try { const u = await API.get("/auth/me", null, { quiet: true }); const normalized = u ? norm.user(u) : null; return ["participant","organizer","admin"].includes(normalized?.role) ? normalized : null; }
    catch (error) { if (error.status === 401 || error.status === 403) { API.setToken(null); return null; } throw error; }
  }

  async function fetchCollection(path) {
    const first = await API.get(path);
    if (Array.isArray(first) || !Array.isArray(first?.content)) return first;
    const count = Math.max(1,Number(first.totalPages)||1);
    if (count > 50) fail("This list is too large to display. Configure server-side pagination or filtering.");
    const result = [...first.content];
    for (let page = 1; page < count; page++) {
      const payload = await API.get(path,{page,size:first.size || first.content.length || 20});
      result.push(...list(payload));
    }
    return result;
  }
  // Static assets may roll out before the API. Only fall back for a missing route.
  async function adminOverview() {
    try { return await API.get(RES.admin.overview); }
    catch (error) {
      if (error.status !== 404) throw error;
      const [events, organizers, complaints, users, auditLog] = await Promise.all(
        ["events", "organizers", "complaints", "users", "auditLog"].map(k => fetchCollection(RES.admin[k])));
      return {
        events: events.filter(x => label(x.status) === "Pending Approval").length,
        organizers: organizers.filter(x => label(x.status) === "Pending").length,
        complaints: complaints.filter(x => label(x.status) === "Open").length,
        users: users.length, auditLog: auditLog.slice(0, 10)
      };
    }
  }
  async function loadRemote({ role = "", file = "" } = {}) {
    context = { role, file };
    connectionError = ""; eventsError = "";
    const isPublic = !role || (role === "participant" && PUBLIC_PAGES.includes(file)) || (role === "admin" && file === "login");
    try { session = API.hasSession() ? await fetchSession() : null; }
    catch (error) {
      session = null; connectionError = error.message;
      if (!isPublic) throw error;
    }
    const inRole = Boolean(session && role && session.role === role);
    const calls = (inRole ? NEEDS[role]?.[file] ?? [] : []).map(n => [n, n === "overview" ? adminOverview() : n === "profile" || n === "credits" ? API.get(RES[role][n]) : fetchCollection(RES[role][n])]);
    if (inRole && ["subscription", "ticket-booking"].includes(file)) {
      calls.push(["capabilities", API.get("/capabilities")]);
    }
    const needsEvents = (role === "participant" && (PUBLIC_PAGES.includes(file) || (inRole && file === "ticket-booking"))) || (!role && file === "index");
    if (needsEvents) {
      const req = fetchCollection("/events").catch(error => {
        if (!isPublic) throw error;
        eventsError = error.message; return [];
      });
      calls.push(["publicEvents", req]);
    }
    if (inRole && !(role === "participant" && PUBLIC_PAGES.includes(file))) calls.push(["notices", API.get("/notifications").catch(() => [])]);
    const got = {};
    await Promise.all(calls.map(async ([name, request]) => { got[name] = await request; }));
    checkout = got.capabilities?.payments === true;
    data = build(got, role);
  }

  const reload = () => loadRemote(context);
  const done = async (request, fallback) => {
    const r = await request;
    const message = (typeof r?.message === "string" && r.message) || fallback;
    try { await reload(); } catch { return "Action submitted, but the updated records could not be loaded. Refresh before retrying."; }
    return message;
  };

  async function order(path, body) {
    const slot = "occasio-order:" + session.id + ":" + path + ":" + JSON.stringify(body);
    const key = sessionStorage.getItem(slot) || crypto.randomUUID();
    sessionStorage.setItem(slot, key);
    const result = await API.post(path, body, { headers: { "Idempotency-Key": key } });
    sessionStorage.removeItem(slot);
    return result;
  }

  const remote = {
    /* Sign in, register, one-time codes and password reset */
    async refreshSession() { session = await fetchSession(); return session; },
    register: async v => (await API.post("/auth/register", { name: v.name, email: v.email, phone: v.phone, password: v.password, role: String(v.role).toUpperCase() }))?.message || "Check your email for a verification code.",
    async verifyOtp(email, otp) { const r = await API.post("/auth/verify-otp", { email, otp }); if (r?.accessToken || r?.token) API.setToken(r.accessToken || r.token, r.refreshToken); session = await fetchSession(); },
    resendOtp: async email => (await API.post("/auth/resend-otp", { email }))?.message || "If verification is pending, check your inbox and spam folder.",
    async login(v, admin = false) {
      const r = await API.post(admin ? "/auth/admin/login" : "/auth/login", { email: v.email, password: v.password });
      if (r?.accessToken || r?.token) API.setToken(r.accessToken || r.token, r.refreshToken);
      session = await fetchSession();
      if (!session) fail("Signed in, but the browser did not keep the session. Check the backend CORS and cookie settings (see API_DOCUMENTATION.md).");
      if (admin && session.role !== "admin") { await remote.logout(); fail("This sign-in is for administrators only."); }
      return session;
    },
    async logout() { try { await API.post("/auth/logout", {}, { quiet: true }); } finally { API.setToken(null); session = null; } },
    forgotPassword: async email => (await API.post("/auth/forgot-password", { email }))?.message || "If this email has an account, a code is on its way.",
    resetPassword: async (email, otp, password) => (await API.post("/auth/reset-password", { email, otp, newPassword: password }))?.message || "Password changed. You can sign in now.",

    /* Participant */
    async book(eventId, qty, categoryId) {
      paymentUrl = "";
      const body = { eventId: idv(eventId), quantity: Number(qty) };
      if (categoryId) body.ticketCategoryId = idv(categoryId);
      const r = await order("/participant/bookings", body);
      paymentUrl = API.paymentLink(r?.paymentUrl);
      if (r?.paymentUrl && !paymentUrl) return "Booking submitted. The payment link was not trusted. Check My Tickets before retrying.";
      return paymentUrl ? "Opening secure payment checkout. Your ticket is issued only after server verification." :
        "Booking submitted. Check My Tickets for the server-confirmed payment status.";
    },
    async purchaseCredits() {
      if (!store.checkoutEnabled || verification() !== "Verified") fail("Credit checkout is not configured.");
      paymentUrl = "";
      const r = await order("/organizer/credits/purchases", {});
      paymentUrl = API.paymentLink(r?.paymentUrl);
      if (!paymentUrl) return "Credit order submitted. No verified payment link was returned. Check the credit ledger before retrying.";
      return "Opening secure checkout. Credits appear only after server verification.";
    },
    apply: (eventId, skills) => done(API.post("/participant/applications", { eventId: idv(eventId), skills }), "Application sent. Its status is Pending."),
    withdraw: id => done(API.post(`/participant/applications/${enc(id)}/withdraw`), "Application withdrawn."),
    complain: (appId, text) => done(API.post(`/participant/payments/${enc(appId)}/complaints`, { text }), "Complaint sent to the admin."),
    async saveProfile(role, v) {
      const email = v.email.trim().toLowerCase();
      const result = await API.put('/' + role + '/profile', { email, phone: v.phone, upiId: v.upi?.trim() || null });
      if (email !== session.email.toLowerCase()) {
        API.setToken(null);
        session = null;
        return { verify: email, message: result.message };
      }
      await reload();
      return { message: result.message };
    },
    async markRead() {
      await API.post("/notifications/read");
      data.notices.forEach(n => { n.read = true; });
    },

    /* Organizer */
    async saveEvent(values, submit, id) {
      const body = { ...values, type: String(values.type).toUpperCase(), price: Number(values.price), capacity: Number(values.capacity), hours: values.hours ? Number(values.hours) : null };
      const saved = id ? await API.put(`/organizer/events/${enc(id)}`, body) : await API.post("/organizer/events", body);
      const eventId = id || saved?.id;
      if (submit) {
        if (eventId == null) fail("Saved as a draft, but the server did not return its id. Open My events to submit it.");
        try { await API.post(`/organizer/events/${enc(eventId)}/submit`); }
        catch (error) {   // the draft exists now: tell the page its id so a retry updates it instead of creating a second draft
          await reload().catch(() => {});
          error.message = `Saved as a draft, but it was not submitted. ${error.message}`; error.savedId = eventId; throw error;
        }
      }
      try { await reload(); } catch { return "Event saved on the server. Refresh My Events to see its latest status."; } return submit ? "Submitted for admin approval." : "Draft saved.";
    },
    cancelEvent: (id, reason) => done(API.post(`/organizer/events/${enc(id)}/cancel`, { reason: reason.trim() }), "Event cancelled. Tickets are no longer valid."),
    decide: (id, status) => done(API.post(`/organizer/applications/${enc(id)}/decision`, { decision: status.toUpperCase() }), `Application ${status.toLowerCase()}.`),
    async scan(code, manualReason = "") {
      try {
        return await done(API.post("/organizer/scan", { code: code.trim(), manualReason: manualReason || null }), "Scan recorded.");
      } catch (error) {
        // A rejected credential also creates a scan log entry.
        if (error.status === 409) {
          try {
            data.scanLog = (await fetchCollection(RES.organizer.scanLog)).map(norm.log);
          } catch {
            error.message += " Refresh to see the latest scan log.";
          }
        }
        throw error;
      }
    },
    markPaid: (appId, ref) => done(API.post(`/organizer/payments/${enc(appId)}/mark-paid`, { reference: ref.trim() || null }), "Marked as paid (organizer-reported)."),

    /* Admin */
    setUserStatus: (id, status) => done(API.post(`/admin/users/${enc(id)}/status`, { status: status.toUpperCase() }), `User is now ${status.toLowerCase()}.`),
    verify: (id, status, note) => done(API.post(`/admin/organizers/${enc(id)}/verification`, { decision: status.toUpperCase(), note: note.trim() }), `Organizer ${status.toLowerCase()}.`),
    review: (id, status, note) => done(API.post(`/admin/events/${enc(id)}/review`, { decision: status.toUpperCase(), note: note.trim() }), `Event ${status.toLowerCase()}.`),
    resolve: (id, outcome, note) => done(API.post(`/admin/complaints/${enc(id)}/resolve`, { outcome: outcome.toUpperCase(), note: note.trim() }), "Complaint resolved.")
  };

  const store = {
    get checkoutEnabled() { return checkout && API.creditCheckoutEnabled; },
    same, today, event, app, credits, seats, attendanceStatus, scanLog, verification,
    get data() { return data; }, get session() { return session; },
    get connectionError() { return connectionError; }, get eventsError() { return eventsError; },
    get ME() { return session?.name ?? ""; }, get ORG() { return session?.org ?? ""; },
    takePaymentUrl() { const u = paymentUrl; paymentUrl = ""; return u; },
    /* Called once before a page draws. In API mode it also finds out who is signed in. */
    async load(ctx) { await loadRemote(ctx); }
  };
  return Object.assign(store, remote);
})();
