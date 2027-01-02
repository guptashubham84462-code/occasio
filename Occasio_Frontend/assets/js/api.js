/* Backend connection (the only place that calls fetch).
   Set CONFIG.baseUrl to the deployed Spring Boot API; there is no offline data fallback.
   Every endpoint, request and response is described in API_DOCUMENTATION.md. */
window.OccasioAPI = (() => {
  // The backend must enforce payment availability, policy and verification.
  const CONFIG = Object.freeze({
    baseUrl: ["localhost", "127.0.0.1", "[::1]"].includes(window.location.hostname)
      ? "http://localhost:8080/api" : "https://occasio-j7f7.onrender.com/api",
    enableCreditCheckout: true,
    paymentHosts: ["razorpay.com", "rzp.io", "checkout.razorpay.com", "pay.razorpay.com"]
  });
  const API_BASE_URL = CONFIG.baseUrl.trim().replace(/\/+$/, "");
  const TIMEOUT_MS = 20000;
  let connected = false;
  const pending = new Set();
  const guarded = new Set(["/auth/register", "/auth/resend-otp", "/auth/forgot-password", "/auth/verify-otp", "/auth/reset-password"]);
  const TOKEN_KEY = "occasio-token";

  /* A token is stored only if the backend returns one in the login response.
     An HttpOnly session cookie is safer and needs no code here, because every call sends cookies. */
  const token = {
    get() { try { return sessionStorage.getItem(TOKEN_KEY); } catch { return null; } },
    set(value) { try { value ? sessionStorage.setItem(TOKEN_KEY, value) : sessionStorage.removeItem(TOKEN_KEY); } catch { /* storage blocked */ } }
  };

  const REFRESH_KEY = "occasio-refresh";
  function setToken(access, refresh) {
    token.set(access);
    try {
      if (access && refresh) sessionStorage.setItem(REFRESH_KEY, refresh);
      else sessionStorage.removeItem(REFRESH_KEY);
    } catch { /* blocked storage is detected by /auth/me */ }
  }

  // Parallel dashboard requests share one rotation to avoid reusing a refresh token.
  let rotating;
  async function renew(previous) {
    if (previous !== token.get()) return Boolean(token.get());
    if (rotating) return rotating;
    let refreshToken;
    try { refreshToken = sessionStorage.getItem(REFRESH_KEY); } catch { return false; }
    if (!refreshToken) return false;
    rotating = request("/auth/refresh", { method: "POST", body: { refreshToken }, quiet: true, retry: false })
      .then(r => {
        if (token.get() !== previous || !r?.token || !r.refreshToken) return false;
        setToken(r.token, r.refreshToken);
        return true;
      }).catch(error => {
        if (error.status !== 401 && error.status !== 403) throw error;
        return false;
      }).finally(() => { rotating = null; });
    return rotating;
  }

  // Clear tokens persisted by the previous version; never restore them.
  try { localStorage.removeItem(TOKEN_KEY); } catch {}
  function paymentLink(value) {
    try {
      const u = new URL(value);
      return u.protocol === "https:" && !u.username && !u.password && (!u.port || u.port === "443") && CONFIG.paymentHosts.includes(u.hostname) ? u.href : "";
    } catch { return ""; }
  }
  class ApiError extends Error {
    constructor(message, status = 0, code = "") { super(message); this.name = "ApiError"; this.status = status; this.code = code; }
  }

  const FRIENDLY = {
    400: "Please check the details you entered and try again.", 401: "Please sign in again.",
    403: "You do not have permission to do this.", 404: "We could not find that.",
    409: "This was changed by someone else. Refresh the page and try again.", 422: "Please check the details you entered and try again.",
    429: "Too many attempts. Please wait a moment and try again."
  };

  /* Spring validation errors may arrive as {errors:{field:"message"}} or {errors:[{message}]}. */
  function messageFrom(payload, status) {
    if (status === 503 && payload?.code === "EMAIL_DISABLED")
      return "Email verification is turned off. Contact the administrator to enable email delivery.";
    if (status === 503 && payload?.code === "EMAIL_DELIVERY_FAILED")
      return "We couldn't send your verification email. Please try again later.";
    if (status >= 500) return "Something went wrong on our side. Please try again.";   // never show server internals
    const e = payload?.errors;
    const fields = Array.isArray(e) ? e.map(x => x?.message || x?.defaultMessage || x) : e && typeof e === "object" ? Object.values(e) : [];
    return fields.filter(x => typeof x === "string").join(" ") || (typeof payload?.message === "string" && payload.message) ||
      FRIENDLY[status] || (status >= 500 ? "Something went wrong on our side. Please try again." : `Request failed (${status}).`);
  }

  async function request(path, { method = "GET", body, params, headers = {}, quiet = false, retry = true } = {}) {
    if (!API_BASE_URL) throw new ApiError("Backend URL is not configured.");
    const query = params ? new URLSearchParams(Object.entries(params).filter(([, v]) => v !== "" && v != null)).toString() : "";
    const saved = token.get();
    const guard = method === "POST" && guarded.has(path);
    if (guard && pending.has(path)) throw new ApiError("This request is already in progress.", 409, "IN_PROGRESS");
    if (guard) pending.add(path);
    const controller = new AbortController(), timer = setTimeout(() => controller.abort(), connected ? TIMEOUT_MS : 90000);
    let response, text;
    try {
      response = await fetch(API_BASE_URL + path + (query ? "?" + query : ""), {
        method, credentials: "include", signal: controller.signal,
        headers: { Accept: "application/json", ...(body !== undefined ? { "Content-Type": "application/json" } : {}), ...(saved ? { Authorization: `Bearer ${saved}` } : {}), ...headers },
        body: body === undefined ? undefined : JSON.stringify(body)
      });
      connected = true;
      text = response.status === 204 ? "" : await response.text();
    } catch (error) {
      throw new ApiError(error.name === "AbortError" ? (guard ? "The request timed out. Check your inbox or sign-in status before retrying." : "The server took too long to answer. Please try again.") : "Unable to connect to Occasio services. Please try again shortly.", 0, "NETWORK");
    } finally { clearTimeout(timer); if (guard) pending.delete(path); }

    let payload = null;
    if (text) { try { payload = JSON.parse(text); } catch { if (response.ok) throw new ApiError("The server returned an unexpected response. Check the API base URL.", response.status, "INVALID_RESPONSE"); } }
    if (!response.ok) {
      const protectedCall = !path.startsWith("/auth/") || ["/auth/me", "/auth/logout"].includes(path);
      if (response.status === 401 && protectedCall) {
        if (retry && saved && await renew(saved))
          return request(path, { method, body, params, headers, quiet, retry: false });
        if (saved === token.get()) setToken(null);
        if (!quiet) api.onUnauthorized?.();
      }
      throw new ApiError(messageFrom(payload, response.status), response.status, typeof payload?.code === "string" ? payload.code : "");
    }
    return payload;
  }

  const api = {
    enabled: Boolean(API_BASE_URL), baseUrl: API_BASE_URL, creditCheckoutEnabled: CONFIG.enableCreditCheckout, paymentLink, ApiError, request,
    hasSession: () => Boolean(token.get()),
    setToken,
    onUnauthorized: null,   // app.js sets this: called once when a protected call returns 401
    get: (path, params, options) => request(path, { params, ...options }),
    post: (path, body = {}, options) => request(path, { method: "POST", body, ...options }),
    put: (path, body = {}, options) => request(path, { method: "PUT", body, ...options }),
    patch: (path, body = {}, options) => request(path, { method: "PATCH", body, ...options }),
    del: (path, options) => request(path, { method: "DELETE", ...options })
  };
  return api;
})();
