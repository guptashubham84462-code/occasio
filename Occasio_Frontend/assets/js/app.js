/* Pages and interactions. All dynamic text goes through html``, which escapes it.
   Sections, in order: templating, formatting, artwork, shared pieces, public pages,
   sign in, participant, organizer, admin, app shell, dialogs, events. */
(() => {
const S = window.Store, API = window.OccasioAPI, same = S.same;

/* ---------- Safe templating ---------- */
class Raw { constructor(s) { this.s = s; } toString() { return this.s; } }
const escapeText = v => String(v).replace(/[&<>"']/g, c => ({ "&":"&amp;","<":"&lt;",">":"&gt;",'"':"&quot;","'":"&#39;" }[c]));
const render = v => v instanceof Raw ? v.s : Array.isArray(v) ? v.map(render).join("") : v === false || v == null ? "" : escapeText(v);
const html = (parts, ...values) => new Raw(parts.reduce((out, p, i) => out + p + (i < values.length ? render(values[i]) : ""), ""));
const raw = s => new Raw(s);

/* ---------- Where are we? ---------- */
const parts = location.pathname.split("/");
const folder = parts.at(-2);
const role = ["participant","organizer","admin"].includes(folder) ? folder : "";
const file = (parts.at(-1) || "index.html").replace(".html", "") || "index";
const page = document.body.dataset.page;
const root = role ? "../" : "";
const url = path => root + path;
const query = new URLSearchParams(location.search);
const here = `${role ? role + "/" : ""}${file}.html${location.search}`;
const me = () => S.session;
const isParticipant = () => me()?.role === "participant";
const openPages = ["enjoy-events","work-events","event-details","job-details"];   // participant pages anyone may open
const isPrivate = () => !!role && !(role === "participant" && openPages.includes(file)) && !(role === "admin" && file === "login");
const loginUrl = () => url(role === "admin" ? "admin/login.html" : "login.html") + "?next=" + encodeURIComponent(here);

/* ---------- Formatting ---------- */
const money = n => "₹" + Number(n).toLocaleString("en-IN");
const day = iso => iso && !isNaN(new Date(iso + "T00:00:00")) ? new Date(iso + "T00:00:00").toLocaleDateString("en-GB", { weekday:"short", day:"numeric", month:"short", year:"numeric" }) : "-";
const clock = t => t ? new Date("2000-01-01T" + t).toLocaleTimeString("en-US", { hour:"numeric", minute:"2-digit" }) : "-";
const tones = { Approved:"good", Accepted:"good", Verified:"good", Paid:"good", Confirmed:"good", Completed:"good", Active:"good", Resolved:"good",
  Pending:"wait", "Pending Approval":"wait", Open:"wait", "Checked In":"wait", Rejected:"bad", Suspended:"bad", Absent:"bad", Disputed:"bad", Cancelled:"bad" };
const pill = status => html`<span class="pill ${tones[status] || ""}">${status === "Paid" ? "Paid (organizer-reported)" : status}</span>`;

/* ---------- Icons and artwork ---------- */
const paths = {
  grid:"M4 4h6v6H4zM14 4h6v6h-6zM4 14h6v6H4zM14 14h6v6h-6z", calendar:"M4 6h16v14H4zM4 10h16M8 3v5M16 3v5",
  ticket:"M3 7h18v3a2 2 0 000 4v3H3v-3a2 2 0 000-4zM15 7v10", work:"M3 8h18v11H3zM9 8V5h6v3M3 13h18",
  users:"M9 11a3 3 0 100-6 3 3 0 000 6zM3 20c0-4 2-6 6-6s6 2 6 6M16 5a3 3 0 010 6M18 14c2 1 3 3 3 6",
  user:"M12 12a4 4 0 100-8 4 4 0 000 8zM4 21c0-4 3-7 8-7s8 3 8 7", wallet:"M3 6h16v14H3zM3 10h18v6h-6a3 3 0 010-6",
  check:"M5 12l5 5L20 7", pin:"M12 21s7-6 7-12a7 7 0 10-14 0c0 6 7 12 7 12zM12 11a2 2 0 100-4 2 2 0 000 4z",
  file:"M6 3h8l4 4v14H6zM9 12h6M9 16h6", clock:"M12 21a9 9 0 100-18 9 9 0 000 18zM12 7v5l4 2",
  shield:"M12 3l8 3v6c0 5-4 8-8 9-4-1-8-4-8-9V6z", scan:"M4 8V4h4M16 4h4v4M20 16v4h-4M8 20H4v-4M4 12h16",
  bell:"M6 17V10a6 6 0 0112 0v7l2 2H4zM10 21h4", menu:"M4 7h16M4 12h16M4 17h16", out:"M14 4h6v6M20 4l-9 9M18 14v6H4V6h6"
};
const icon = n => raw(`<svg class="i" viewBox="0 0 24 24" aria-hidden="true"><path d="${paths[n]}"/></svg>`);
const photos = Object.freeze({
  music: "assets/images/events/music.jpg", tech: "assets/images/events/tech.jpg",
  art: "assets/images/events/art.jpg", food: "assets/images/events/food.jpg",
  crew: "assets/images/events/crew.jpg", desk: "assets/images/events/desk.jpg"
});
function safeImage(value, qr = false) {
  if (typeof value !== "string" || !value) return "";
  if (qr && /^data:image\/(png|jpeg|webp);base64,[A-Za-z0-9+/=]+$/i.test(value)) return value;
  try {
    const parsed = new URL(value, location.href);
    if (parsed.username || parsed.password || !["http:", "https:"].includes(parsed.protocol)) return "";
    if (location.protocol === "https:" && parsed.protocol !== "https:") return "";
    return parsed.href;
  } catch { return ""; }
}
function poster(e, eager = false) {
  const fallback = url(photos[e.tone] || photos.music);
  const src = safeImage(e.image) || fallback;
  return html`<img class="poster" src="${src}" data-fallback="${fallback}" alt="" loading="${eager ? "eager" : "lazy"}" decoding="async" ${eager ? raw('fetchpriority="high"') : ""}>`;
}
document.addEventListener("error", e => {
  const image = e.target;
  if (image instanceof HTMLImageElement && image.dataset.fallback) {
    const fallback = image.dataset.fallback; delete image.dataset.fallback; image.src = fallback;
  }
}, true);

/* ---------- Shared pieces ---------- */
const brand = () => html`<a class="brand" href="${url("index.html")}"><img src="${url("assets/images/logos/occassio-logo.svg")}" alt="">occasio</a>`;
const menuButton = html`<button class="icon-btn menu-btn" data-action="menu" aria-label="Menu" aria-controls="public-navigation" aria-expanded="false">${icon("menu")}</button>`;
const publicBar = () => html`<a class="skip" href="#main">Skip to content</a><header class="topbar"><div class="wrap bar">${brand()}
  <nav class="navlinks" id="public-navigation" aria-label="Main navigation">${[["Enjoy Events","participant/enjoy-events.html","enjoy-events"],["Work-Pay","participant/work-events.html","work-events"],["How it works","index.html#how",""]].map(([t,u,f]) => html`<a class="${file===f?"active":""}" href="${url(u)}">${t}</a>`)}${me() ? "" : html`<a class="only-mobile" href="${url("login.html")}">Sign in</a>`}</nav>
  <div class="bar-end">${me() ? html`<a class="btn btn-primary btn-sm" href="${url(`${me().role}/dashboard.html`)}">My dashboard</a>` : html`<a class="btn btn-ghost btn-sm hide-mobile" href="${url("login.html")}">Sign in</a><a class="btn btn-primary btn-sm" href="${url("register.html")}">Get started</a>`}${menuButton}</div></div></header>`;
const footer = () => {
  const col = (title, items) => html`<div><h4>${title}</h4>${items.map(([t,u]) => html`<a href="${url(u)}">${t}</a>`)}</div>`;
  return html`<footer class="footer"><div class="wrap"><div class="footer-grid"><div>${brand()}<p>Go to great events, or get paid to help run them.</p></div>
  ${col("Discover",[["Enjoy Events","participant/enjoy-events.html"],["Work-Pay","participant/work-events.html"]])}
  ${col("Organize",[["Create an account","register.html?role=organizer"],["Sign in","login.html"],["Admin sign in","admin/login.html"]])}
  <div><h4>Policies</h4><button data-action="policy" data-id="privacy">Privacy</button><button data-action="policy" data-id="terms">Terms</button><button data-action="policy" data-id="refunds">Refunds</button></div></div>
  <p class="footer-end">© ${new Date().getFullYear()} Occasio.</p></div></footer>`;
};
const empty = (title, text, action = "", tag = "h3") => html`<div class="empty">${raw(`<${tag}>`)}${title}${raw(`</${tag}>`)}<p>${text}</p>${action}</div>`;
const btn = (label, action, id, style = "outline") => html`<button class="btn btn-sm btn-${style}" data-action="${action}" data-id="${id}">${label}</button>`;
const panel = (title, body, action = "") => html`<section class="panel">${title ? html`<div class="panel-head"><h3>${title}</h3>${action}</div>` : ""}${body}</section>`;
const stats = items => html`<div class="stats">${items.map(([label, value, to]) => html`<a class="stat" href="${to}"><strong>${value}</strong><span>${label}</span></a>`)}</div>`;
const table = (heads, rows, none = "Records will appear here.") => !rows.length ? empty("Nothing here yet", none) :
  html`<div class="table-wrap"><table><thead><tr>${heads.map(h => html`<th scope="col">${h}</th>`)}</tr></thead><tbody>${rows.map(r => html`<tr>${r.map((c,i) => html`<td data-label="${heads[i]}">${c}</td>`)}</tr>`)}</tbody></table></div>`;
const searchable = (heads, rows, none) => {
  const at = heads.indexOf("Status");
  const statuses = at < 0 ? [] : [...new Set(rows.map(r => { const t = document.createElement("template"); t.innerHTML = render(r[at]); return t.content.textContent; }))];
  return html`<section class="panel list">${rows.length ? html`<div class="list-tools">
    <input class="table-filter" id="table-filter" aria-label="Search this list" placeholder="Search this list">
    ${statuses.length > 1 ? html`<div class="chips" role="group" aria-label="Filter by status">${["All", ...statuses].map((s,i) => html`<button class="filter-chip" data-action="status" data-id="${i ? s : ""}" aria-pressed="${i ? "false" : "true"}">${s}</button>`)}</div>` : ""}</div>` : ""}
    ${table(heads, rows, none)}<p class="empty" data-none hidden>No records match.</p></section>`;
};
const facts = items => html`<dl class="facts">${items.map(([k,v]) => html`<div><dt>${k}</dt><dd>${v}</dd></div>`)}</dl>`;
const field = (name, label, attrs = "", value = "") => html`<label class="field"><span>${label}</span><input name="${name}" value="${value}" ${raw(attrs)}></label>`;
const area = (name, label, attrs = "", value = "") => html`<label class="field full"><span>${label}</span><textarea name="${name}" ${raw(attrs)}>${value}</textarea></label>`;
const appName = id => S.app(id)?.name ?? "", appEvent = id => S.event(S.app(id)?.eventId) ?? { id: 0, title: "Unknown event", organizer: "", date: "" };

/* ---------- Public pages ---------- */
const detailLink = e => url(`participant/${e.type === "enjoy" ? "event" : "job"}-details.html?id=${encodeURIComponent(e.id)}`);
const card = e => html`<a class="card ${e.type}" href="${detailLink(e)}" data-category="${e.category}" data-date="${e.date}" data-price="${e.price}" data-text="${(e.title+" "+e.category).toLowerCase()}" data-place="${(e.venue+" "+e.city).toLowerCase()}">
  <div class="card-art">${poster(e)}<span class="datebox"><strong>${Number(e.date.slice(8))}</strong>${new Date(e.date+"T00:00").toLocaleString("en-GB",{month:"short"})}</span></div>
  <div class="card-body"><h3>${e.title}</h3><p>${icon("pin")}${e.venue}</p><p>${icon("clock")}${day(e.date)}, ${clock(e.time)}</p></div>
  <div class="stub"><span><strong>${money(e.price)}</strong> ${e.type === "work" ? "per shift" : "per ticket"}</span><b>${e.type === "work" ? "View and apply" : "Book now"}</b></div></a>`;
const live = type => S.data.events.filter(e => ["enjoy","work"].includes(e.type) && e.status === "Approved" && e.date >= S.today() && (!type || e.type === type)).sort((a,b) => a.date.localeCompare(b.date));

function home() {
  const enjoy = live("enjoy"), work = live("work"), lead = enjoy[0] || work[0];
  const featured = lead ? html`<a class="home-feature" href="${detailLink(lead)}">
      ${poster(lead, true)}<span class="feature-shade"></span>
      <span class="feature-kicker">${lead.category || "LIVE EXPERIENCE"}</span>
      <span class="feature-copy"><small>${day(lead.date)} · ${lead.city}</small><strong>${lead.title}</strong><span>${lead.venue} <b>${money(lead.price)}</b></span></span>
      <span class="feature-arrow">↗</span>
    </a>` : html`<div class="home-feature feature-empty"><img class="poster" src="${url("assets/images/events/music.jpg")}" alt="Audience enjoying a live event" fetchpriority="high"><span class="feature-shade"></span><div class="feature-copy"><strong>Discover events.<br>Find your next opportunity.</strong></div></div>`;
  return html`${publicBar()}<main id="main" class="home-page">
    <section class="home-hero"><div class="wrap home-hero-grid"><div class="home-intro">
      <div class="eyebrow"><span class="eyebrow-dot"></span> THE CITY IS YOURS TO EXPLORE</div>
      <h1>Make room for<br><em>something</em> memorable.</h1>
      <p>From front-row moments to behind-the-scenes opportunities, find your place in the events that bring people together.</p>
      <div class="home-actions"><a class="btn btn-primary" href="participant/enjoy-events.html">Explore experiences <span>↗</span></a><a class="text-link" href="participant/work-events.html">Find paid event work <span>→</span></a></div>

    </div><div class="home-visual">${featured}</div></div>
    
    </section>
    <section class="home-search-wrap"><div class="wrap"><form class="home-search" id="home-search">
      <label><span>WHAT ARE YOU LOOKING FOR?</span><select name="type"><option value="enjoy">Experiences to enjoy</option><option value="work">Paid event opportunities</option></select></label>
      <label><span>KEYWORD OR CATEGORY</span><input name="q" placeholder="Music, design, technology…"></label>
      <label><span>WHERE</span><input name="location" placeholder="Mumbai, Bandra…"></label>
      <label><span>WHEN</span><input name="date" type="date"></label>
      <button class="search-submit" aria-label="Search events">↗</button>
    </form></div></section>
    <section class="home-section wrap"><div class="section-intro"><div><div class="eyebrow dark"><span class="eyebrow-dot"></span> HANDPICKED FOR YOUR CALENDAR</div><h2>Worth stepping<br>out for<span>.</span></h2></div><div class="section-aside"><p>Good plans are closer than you think. Find a new favourite, meet your kind of people and make a day of it.</p><a class="text-link" href="participant/enjoy-events.html">All experiences <span>↗</span></a></div></div>
      <div class="editorial-grid">${enjoy.slice(0,3).map((e,i)=>html`<a class="editorial-card editorial-${i+1}" href="${detailLink(e)}"><div class="editorial-image">${poster(e)}<span class="image-cta">↗</span></div><div class="editorial-meta"><span>${e.category || "EXPERIENCE"}</span><span>${day(e.date)}</span></div><h3>${e.title}</h3><p>${e.venue}, ${e.city}</p><div class="editorial-foot"><strong>${money(e.price)}</strong><span>Explore event ↗</span></div></a>`)}</div>
      ${!enjoy.length ? S.eventsError ? empty("Events are temporarily unavailable","Please try again shortly.",btn("Try again","retry","")) : empty("No upcoming events","New approved events will appear here.") : ""}
    </section>
    <section class="work-feature-section"><div class="wrap work-feature-grid"><div class="work-image"><img src="${url("assets/images/events/work-team.jpg")}" alt="Event team working together" loading="lazy"><span class="work-image-label">BE PART OF THE MAGIC</span></div><div class="work-copy"><div class="eyebrow"><span class="eyebrow-dot"></span> YOUR ENERGY. YOUR OPPORTUNITY.</div><h2>Love the buzz?<br><em>Work the room.</em></h2><p>Get closer to the action. Discover paid shifts at live events, apply with your skills and build experience while the city comes alive.</p><div class="work-points"><span>${icon("check")} <b>Event opportunities</b></span><span>${icon("check")} <b>Pay shown upfront</b></span><span>${icon("check")} <b>Track your Work Pass</b></span></div><a class="btn btn-light" href="participant/work-events.html">Explore paid shifts <span>↗</span></a></div></div></section>
    <section class="home-section wrap work-list-section"><div class="section-intro compact"><div><div class="eyebrow dark"><span class="eyebrow-dot"></span> BEHIND EVERY GREAT EVENT</div><h2>Find your next<br>crew call<span>.</span></h2></div><div class="section-aside"><p>Bring your skills, meet great teams and get paid to help create unforgettable experiences.</p><a class="text-link" href="participant/work-events.html">All opportunities <span>↗</span></a></div></div>
      <div class="opportunity-list">${work.slice(0,3).map((e,i)=>html`<a class="opportunity-row" href="${detailLink(e)}"><span class="op-main"><strong>${e.title}</strong><small>${e.venue}, ${e.city} · ${day(e.date)}</small></span><span class="op-category">${e.category || "EVENT CREW"}</span><strong class="op-pay">${money(e.price)}<small> / shift</small></strong><span class="op-arrow">↗</span></a>`)}</div>
      ${!work.length ? S.eventsError ? empty("Work opportunities are temporarily unavailable","Please try again shortly.",btn("Try again","retry","")) : empty("No open shifts right now","New paid opportunities will appear here.") : ""}
    </section>
    <section class="how-section"><div class="wrap"><div class="how-heading"><div class="eyebrow"><span class="eyebrow-dot"></span> SIMPLE BY DESIGN</div><h2>One platform.<br><em>Two ways to belong.</em></h2></div><div class="how-columns"><article><span class="how-number">01 / ATTEND</span><h3>Show up for<br>the good stuff.</h3><p>Discover an event, book your spot and keep your ticket ready. Your next story is only a few taps away.</p><a href="participant/enjoy-events.html">Find an experience ↗</a></article><article><span class="how-number">02 / WORK</span><h3>Help make<br>it happen.</h3><p>Find a shift that fits, apply with confidence and manage your Work Pass from one place.</p><a href="participant/work-events.html">Find a paid shift ↗</a></article></div></div></section>
    <section class="organizer-cta wrap"><div><div class="eyebrow"><span class="eyebrow-dot"></span> FOR THE PEOPLE WHO BRING US TOGETHER</div><h2>Have an idea worth<br>bringing to life?</h2><p>Build your audience, manage your crew and bring your next event to Occasio.</p><a class="btn btn-primary" href="register.html?role=organizer">Start organizing <span>↗</span></a></div><div class="organizer-art"><span class="orbit orbit-one"></span><span class="orbit orbit-two"></span><span class="orbit-core">O</span><span class="orbit-caption">MAKE<br>IT HAPPEN</span></div></section>
  </main>${footer()}`;
}

function listing(type) {
  const list = live(type), work = type === "work";
  return html`${publicBar()}<main id="main"><div class="banner ${type}"><div class="wrap"><h1>${work ? "Work-Pay Events" : "Enjoy Events"}</h1><p>${work ? "Temporary event shifts, with pay shown up front." : "Approved concerts, festivals, workshops and more."}</p></div></div>
  <div class="wrap section"><div class="filters">
    <input id="f-text" aria-label="Name or category" placeholder="Search by name or category" value="${query.get("q") || ""}">
    <input id="f-place" aria-label="Area or city" placeholder="Area or city" value="${query.get("location") || ""}">
    <input id="f-date" type="date" aria-label="Date" value="${query.get("date") || ""}">
    ${work ? "" : html`<select id="f-category" aria-label="Category"><option value="">All categories</option>${[...new Set(list.map(e => e.category))].map(c => html`<option>${c}</option>`)}</select>`}
    <select id="f-sort" aria-label="Sort by"><option value="date">Soonest first</option><option value="low">Price: low to high</option><option value="high">Price: high to low</option></select>
    <button class="btn btn-ghost" data-action="clear-filters">Clear</button></div>
  <div class="results-head"><p id="result-count" role="status" aria-live="polite"></p></div><div class="grid" id="results">${list.map(card)}</div>
  <div id="no-results" hidden>${S.eventsError ? empty("Events could not be loaded","Please try again shortly.",btn("Try again","retry","")) : list.length ? empty("No matches", "Try another word, area or date.") : empty("No upcoming listings","Approved events will appear here when available.")}</div></div></main>${footer()}`;
}

function detail(type) {
  const e = S.event(query.get("id"));
  const work = type === "work";
  if (S.eventsError) return html`${publicBar()}<main id="main" class="wrap section">${empty("Event details are temporarily unavailable","Please try again shortly.",btn("Try again","retry",""),"h1")}</main>${footer()}`;
  if (!e || e.type !== type || e.status !== "Approved" || e.date < S.today()) return html`${publicBar()}<main id="main" class="wrap section">${empty("This listing is not available", "It may be waiting for approval, already finished or no longer open.", html`<a class="btn btn-primary" href="${work ? "work-events.html" : "enjoy-events.html"}">Browse ${work ? "shifts" : "events"}</a>`, "h1")}</main>${footer()}`;
  const left = S.seats(e);
  const mine = isParticipant() && S.data.applications.find(a => same(a.eventId, e.id) && ownApp(a));
  const action = left < 1 ? html`<button class="btn btn-primary btn-block" disabled>${work ? "Positions filled" : "Sold out"}</button>`
    : !me() ? html`<a class="btn btn-primary btn-block" href="${url("login.html")}?next=${encodeURIComponent(`participant/${work ? "job" : "event"}-details.html?id=${e.id}`)}">Sign in to ${work ? "apply" : "book tickets"}</a><p class="hint">New to Occasio? <a href="${url("register.html")}">Create an account</a></p>`
    : !isParticipant() ? html`<p class="note">Please use a participant account to ${work ? "apply for shifts" : "book tickets"}.</p>`
    : !work ? html`<a class="btn btn-primary btn-block" href="ticket-booking.html?id=${e.id}">Book tickets</a>`
    : mine ? html`<p>Your application: ${pill(mine.status)}</p><a class="btn btn-outline btn-block" href="my-applications.html">View my applications</a>`
    : html`<form data-form="apply" data-id="${e.id}">${area("skills","Your relevant skills or experience",'required minlength="10" maxlength="500"')}<p class="hint">Your phone number may be shared with the organizer if you are selected.</p><button class="btn btn-primary btn-block">Apply for this shift</button></form>`;
  return html`${publicBar()}<main id="main" class="wrap section detail ${type}"><div>
    <div class="detail-art">${poster(e, true)}</div><span class="chip">${e.category}</span><h1>${e.title}</h1><p class="muted">Organized by ${e.organizer}</p>
    <h2>About this ${work ? "shift" : "event"}</h2><p>${e.description}</p>
    ${work ? html`<h2>Pay and attendance</h2><p>The organizer pays you directly after the shift. Occasio records the status but does not hold or verify the money. Your Work Pass is scanned on arrival and on leaving.</p><p class="note">Never share a UPI PIN, banking password or OTP with anyone.</p>`
      : html`<h2>Cancellation and refunds</h2><p>Review the event’s published cancellation policy before placing an order. Contact the organizer if it has not been published.</p>`}</div>
    <aside class="panel buy"><p class="price"><strong>${money(e.price)}</strong> ${work ? "per shift" : "per ticket"}</p>
    ${facts([["Date",day(e.date)],["Starts",clock(e.time)],...(work ? [["Duration",`${e.hours || "-"} hours`],["Positions left",left]] : [["Seats left",left]]),["Venue",`${e.venue}, ${e.city}`]])}${action}</aside></main>${footer()}`;
}

function booking() {
  const e = S.event(query.get("id"));
  if (!e || e.type !== "enjoy" || e.status !== "Approved" || e.date < S.today()) return empty("This event is not open for booking", "Choose another event.", html`<a class="btn btn-primary" href="enjoy-events.html">Browse events</a>`);
  if (S.seats(e) < 1) return empty("Sold out", "No seats are left.");
  const categories = e.ticketCategories || [];
  const first = categories.find(c => c.seatsLeft > 0);
  const price = first?.price ?? e.price;
  return panel(e.title, html`<p class="muted">${day(e.date)}, ${clock(e.time)} at ${e.venue}</p>
  <form data-form="book" data-id="${e.id}" data-price="${price}">
  ${categories.length ? html`<label class="field"><span>Ticket category</span><select id="ticket-category" name="categoryId" required>${categories.map(c=>html`<option value="${c.id}" data-price="${c.price}" data-left="${c.seatsLeft}" ${c.seatsLeft<=0?raw("disabled"):""} ${c===first?raw("selected"):""}>${c.name} · ${money(c.price)} · ${c.seatsLeft} left</option>`)}</select></label>` : ""}
  ${field("qty","Number of tickets",`id="qty" type="number" min="1" max="${Math.min(6,first?.seatsLeft ?? S.seats(e))}" required`,1)}
  <div class="booking-summary">${facts([["Price per ticket",html`<span id="unit-price">${money(price)}</span>`],["Estimated total",html`<span id="total" aria-live="polite">${money(price)}</span>`]])}</div>
  <label class="check"><input type="checkbox" required> I have read the <button class="inline-link" type="button" data-action="policy" data-id="refunds">cancellation and refund information.</button></label>
  <p class="hint">Final amount and availability are confirmed during checkout. Your ticket becomes valid only after payment verification.</p>
  <button class="btn btn-primary btn-block">Continue to checkout</button></form>`);

}

/* ---------- Sign in and register ---------- */
function auth(kind) {
  const register = kind === "register", admin = kind === "admin";
  return html`${publicBar()}<main id="main" class="auth"><aside><h2>${admin ? "Occasio administration" : "One account for both sides of the event."}</h2>
  <ul>${(admin ? ["Verify organizers","Approve or reject every event","Review payment complaints"] : ["Book tickets for events","Apply for paid shifts","Track passes, attendance and payments"]).map(t => html`<li>${icon("check")}${t}</li>`)}</ul></aside>
  <div class="auth-main"><section><h1>${admin ? "Admin sign in" : register ? "Create your account" : "Welcome back"}</h1>
  ${S.connectionError ? html`<p class="note" role="status">Our account service is temporarily unavailable. Please try again shortly.</p>` : ""}<form data-form="auth" data-mode="${kind}">
    ${register ? field("name","Full name",'required autocomplete="name"') : ""}
    ${field("email","Email address",'type="email" required autocomplete="email"')}
    ${register ? html`${field("phone","Mobile number",'type="tel" required pattern="[6-9][0-9]{9}" maxlength="10" inputmode="numeric" title="10-digit Indian mobile number"')}
      <label class="field"><span>I want to join as</span><select name="role"><option value="PARTICIPANT">Participant</option><option value="ORGANIZER" ${query.get("role")==="organizer"?raw("selected"):""}>Organizer</option></select></label>` : ""}
    ${field("password","Password",`type="password" required minlength="8" autocomplete="${register?"new-password":"current-password"}"`)}
    <button class="link-btn" type="button" data-action="show-password">Show password</button>
    ${register ? html`<label class="check"><input type="checkbox" required> I have read the <button class="inline-link" type="button" data-action="policy" data-id="terms">terms information</button> and <button class="inline-link" type="button" data-action="policy" data-id="privacy">privacy information.</button></label>` : ""}
    <button class="btn btn-primary btn-block">${register ? "Create account" : "Sign in"}</button>
    <p class="note" id="auth-message" role="status" hidden></p></form>
  ${admin ? html`<p>Admin accounts are created privately. There is no public registration.</p>` : html`
    <p>${register ? "Already have an account?" : "New to Occasio?"} <a href="${register ? "login.html" : "register.html"}">${register ? "Sign in" : "Create an account"}</a></p>
    ${register ? "" : html`<button class="link-btn" data-action="forgot">Forgot password?</button>`}`}
  </section></div></main>`;
}

/* ---------- Participant ---------- */
const ownApp = () => true; // backend must return only the authenticated participant’s records
const ownByApp = () => true;
const myApps = () => S.data.applications.filter(ownApp);
const myBookings = () => S.data.bookings.filter(ownApp);
const passCard = a => {
  const e = S.event(a.eventId) || {title:"Event unavailable",date:"",time:"",venue:"",city:""}, t = S.data.attendance.find(x => same(x.appId, a.id));
  return t ? ticketStub("work", "Work Pass", e, t.code, pill(S.attendanceStatus(t)), t.qr, ["Not Checked In","Checked In"].includes(S.attendanceStatus(t)))
    : html`<article class="pass work"><div class="pass-top"><span>Work Pass</span><h3>${e.title}</h3></div><div class="pass-bottom"><p>Your pass is being prepared.</p></div></article>`;
};
const ticketStub = (kind, label, e, code, status, qr = "", active = true) => {
  e = e || { title: "Event unavailable", date: "", time: "", venue: "", city: "" };
  const image = active && safeImage(qr, true);
  return html`<article class="pass ${kind}"><div class="pass-top"><span>${label}</span><h3>${e.title}</h3><p>${day(e.date)}, ${clock(e.time)}<br>${e.venue}, ${e.city}</p></div>
    <div class="pass-bottom">${active && image ? html`<div class="qr has-img"><img src="${image}" alt="Entry QR code"></div>` : html`<div class="pass-info">${icon("scan")}<span>${!active ? "Not valid for entry" : "QR not yet available"}</span></div>`}
    ${active && code ? html`<code class="pass-code">${code}</code><button type="button" class="link-btn copy-code" data-action="copy-code" data-id="${code}">Copy reference</button>` : ""}<p>${status}</p></div></article>`;
};

function comingUp() {
  const items = [
    ...myBookings().filter(b => b.status === "Confirmed" && !b.used).map(b => ({ e: S.event(b.eventId), label: "Show your ticket", to: "my-tickets.html" })),
    ...myApps().filter(a => a.status === "Accepted").map(a => ({ e: S.event(a.eventId), label: "Open Work Pass", to: `work-pass.html?id=${a.id}` }))
  ].filter(x => x.e.status === "Approved" && x.e.date >= S.today()).sort((a,b) => a.e.date.localeCompare(b.e.date));
  if (!items.length) return "";
  const { e, label, to } = items[0];
  return html`<section class="next ${e.type}"><div><span>Coming up next</span><h2>${e.title}</h2><p>${day(e.date)}, ${clock(e.time)} at ${e.venue}</p></div><a class="btn btn-light" href="${to}">${label}</a></section>`;
}
const participant = {
  dashboard: () => html`${comingUp()}${stats([["Tickets",myBookings().length,"my-tickets.html"],["Applications",myApps().length,"my-applications.html"],["Work passes",myApps().filter(a=>a.status==="Accepted").length,"work-pass.html"],["Payments pending",S.data.payments.filter(p=>ownByApp(p)&&p.status==="Pending").length,"payment-history.html"]])}
    ${panel("Your applications", table(["Shift","Date","Status"], myApps().map(a => { const e=S.event(a.eventId); return [e.title, day(e.date), pill(a.status)]; })), html`<a href="work-events.html">Find shifts</a>`)}`,
  "my-tickets": () => myBookings().length ? html`<div class="passes">${myBookings().flatMap(b => b.tickets?.length ? b.tickets.map((t,i) => ticketStub("enjoy", `${b.category || "Ticket"} · ${i+1} of ${b.tickets.length}`, S.event(b.eventId), t.code, pill(t.used ? "Used" : t.status || b.status), t.qr, b.status === "Confirmed" && !t.used && ["","Valid","Active","Issued","Confirmed"].includes(t.status))) : [ticketStub("enjoy", `${b.category || "Booking"} · ${b.qty} ticket${b.qty===1?"":"s"}`, S.event(b.eventId), b.code, pill(b.used ? "Used" : b.status), b.qr, b.status === "Confirmed" && !b.used && b.qty===1)])}</div>`
    : empty("No tickets yet","Book an event and your ticket appears here.",html`<a class="btn btn-primary" href="enjoy-events.html">Browse events</a>`),
  "my-applications": () => searchable(["Shift","Applied","Status","Action"], myApps().map(a => [S.event(a.eventId).title, day(a.date), pill(a.status),
    a.status==="Accepted" ? html`<a href="work-pass.html?id=${a.id}">Open Work Pass</a>` : a.status==="Pending" ? btn("Withdraw","withdraw",a.id) : "-"]), "Apply for a shift to see it here."),
  "work-pass": () => { const list = myApps().filter(a => a.status==="Accepted" && (!query.get("id") || same(a.id, query.get("id"))));
    return list.length ? html`<div class="passes">${list.map(passCard)}</div><p class="note">Show this code to event staff when you arrive and again when you leave.</p>` : empty("No Work Pass yet","A pass is issued after an organizer accepts you."); },
  "my-attendance": () => searchable(["Shift","Check-in","Check-out","Status"], S.data.attendance.filter(ownByApp).map(t => [appEvent(t.appId).title, t.in||"-", t.out||"-", pill(S.attendanceStatus(t))])),
  "payment-history": () => searchable(["Shift","Amount","Reference","Status","Action"], S.data.payments.filter(ownByApp).map(p => {
    const all = S.data.complaints.filter(x => same(x.appId, p.appId)), c = all.find(x => x.status === "Open") || all.at(-1);   // an open complaint wins over older resolved ones
    return [appEvent(p.appId).title, money(p.amount), p.ref||"-", pill(p.status), c?.status==="Open" ? "Complaint under review" : html`${c ? html`<small>${c.resolution}</small> ` : ""}${p.status!=="Cancelled" ? btn("Report a problem","complain",p.appId) : ""}`]; }))
};

/* ---------- Organizer ---------- */
const myEvents = () => S.data.events.filter(e => e.mine ?? e.organizer === S.ORG);
const myEventIds = () => new Set(myEvents().map(e => String(e.id)));
const ownsEvent = id => myEventIds().has(String(id));
const orgApps = () => S.data.applications.filter(a => ownsEvent(a.eventId));
const verification = () => S.verification();

function ticketCategoryRow(c = {}) {
  return html`<div class="ticket-category-row" data-ticket-row data-id="${c.id ?? ""}">
    <label class="field"><span>Category name</span><input data-field="name" maxlength="60" required placeholder="e.g. General admission" value="${c.name || ""}"></label>
    <label class="field"><span>Price (₹)</span><input data-field="price" type="number" min="0" step="0.01" required value="${c.price ?? ""}"></label>
    <label class="field"><span>Inventory</span><input data-field="capacity" type="number" min="1" step="1" required value="${c.capacity ?? ""}"></label>
    <button type="button" class="btn btn-outline remove-category" data-action="remove-ticket-category" aria-label="Remove ticket category">Remove</button>
  </div>`;
}
function ticketCategoriesFrom(form) {
  return [...form.querySelectorAll("[data-ticket-row]")].map(row => {
    const v = name => row.querySelector(`[data-field="${name}"]`).value.trim();
    const category = {name:v("name"), price:Number(v("price")), capacity:Number(v("capacity"))};
    if (row.dataset.id) category.id = row.dataset.id;
    return category;
  });
}
function eventForm() {
  const e = (query.get("id") && myEvents().find(x => same(x.id, query.get("id")) && ["Draft","Rejected"].includes(x.status))) || { type:"enjoy" };
  return html`${e.note ? html`<p class="note">Rejected: ${e.note}</p>` : ""}<form class="panel" data-form="event" data-id="${e.id || ""}"><div class="form-grid">
    ${field("title","Event title",'required maxlength="90"',e.title)}
    <label class="field"><span>Event type</span><select name="type" id="event-type"><option value="enjoy">Enjoy Event</option><option value="work" ${e.type==="work"?raw("selected"):""}>Work-Pay Event</option></select></label>
    <label class="field" data-only="enjoy"><span>Category</span><select name="category">${["Music","Conference","Workshop","Festival","Exhibition","College event"].map(c => html`<option ${c===e.category?raw("selected"):""}>${c}</option>`)}</select></label>
    ${field("date","Event date",`type="date" required min="${S.today()}"`,e.date)}
    ${field("time","Start time",'type="time" required',e.time)}
    <span data-only="work">${field("hours","Shift duration in hours",'type="number" min="0.01" step="0.01" max="24"',e.hours)}</span>
    ${field("venue","Venue (event location)","required",e.venue)}${field("city","City","required",e.city)}
    ${field("capacity","Seats or people required",'id="capacity" type="number" min="1" required',e.capacity)}
    ${field("price","Ticket price or pay per person (₹)",'id="price" type="number" min="0" step="0.01" required',e.price)}
    ${field("imageUrl","Event image URL (optional)",'type="url" maxlength="2048" pattern="https://.+" placeholder="https://..."',e.image)}
    ${area("description","Description and responsibilities",'required maxlength="1000"',e.description)}</div>
    <section class="category-editor" data-only="enjoy"><div class="panel-head"><div><h3>Ticket categories</h3><p class="hint">Optional. Add separate prices and inventory for General, VIP or other categories. With no categories, the event uses one ticket price and capacity.</p></div><button type="button" class="btn btn-outline btn-sm" data-action="add-ticket-category">Add category</button></div><div id="ticket-category-rows">${(e.ticketCategories || []).map(ticketCategoryRow)}</div></section>
    <div data-only="work"><p class="note">Planned payout: <strong id="budget">₹0</strong>. You pay participants directly; Occasio does not hold this money.</p>
    <label class="check"><input type="checkbox" name="budgetOk" id="budget-ok"> I confirm this budget is available.</label></div>
    <p class="hint">Credit availability and event approval are validated by the server. You have ${S.credits()} credits.</p>
    <div class="form-actions"><button class="btn btn-outline" name="intent" value="draft">Save draft</button><button class="btn btn-primary" name="intent" value="submit">Submit for approval</button></div></form>`;
}

const organizer = {
  dashboard: () => html`${verification()!=="Verified" ? html`<p class="note">Your account must be verified before you can submit events.</p>` : ""}
    ${stats([["Events",myEvents().length,"my-events.html"],["Pending applications",orgApps().filter(a=>a.status==="Pending").length,"applications.html"],["Selected participants",orgApps().filter(a=>a.status==="Accepted").length,"selected-participants.html"],["Event credits",S.credits(),"subscription.html"]])}
    ${panel("Your events", table(["Event","Date","Status"], myEvents().map(e => [html`<a href="event-details.html?id=${e.id}">${e.title}</a>`, day(e.date), pill(e.status)])), html`<a class="btn btn-primary btn-sm" href="create-event.html">Create event</a>`)}`,
  "create-event": eventForm,
  "my-events": () => searchable(["Event","Type","Date","Status","Action"], myEvents().map(e => [e.title, e.type==="work"?"Work-Pay":"Enjoy", day(e.date), pill(e.status),
    ["Draft","Rejected"].includes(e.status) ? html`<a href="create-event.html?id=${e.id}">${e.status==="Draft"?"Edit draft":"Fix and resubmit"}</a>` : html`<a href="event-details.html?id=${e.id}">View</a>`])),
  "event-details": () => { const e = myEvents().find(x => same(x.id, query.get("id"))); if (!e) return empty("Event not found","Choose an event from your list.",html`<a class="btn btn-primary" href="my-events.html">My events</a>`);
    return panel(e.title, html`<p>${pill(e.status)}</p><p>${e.description}</p>${facts([["Date",day(e.date)],["Starts",clock(e.time)],["Venue",`${e.venue}, ${e.city}`],[e.type==="work"?"Pay per person":"Ticket price",money(e.price)],[e.type==="work"?"Positions left":"Seats left",S.seats(e)],...(e.note?[["Note",e.note]]:[])])}${["Approved","Pending Approval"].includes(e.status) ? btn("Cancel this event","cancel-event",e.id) : ""}`); },
  applications: () => searchable(["Applicant","Shift","Experience","Status","Action"], orgApps().map(a => [a.name, S.event(a.eventId).title, html`<span class="wrap-text">${a.skills}</span>`, pill(a.status),
    a.status==="Pending" ? html`<div class="actions">${btn("Accept","accept",a.id,"primary")}${btn("Reject","reject",a.id)}</div>` : "-"])),
  "selected-participants": () => searchable(["Participant","Shift","Work Pass","Phone","Attendance"], orgApps().filter(a=>a.status==="Accepted").map(a => { const t=S.data.attendance.find(x=>same(x.appId,a.id));
    return [a.name, S.event(a.eventId).title, t ? (t.status === "Completed" || t.status === "Absent" ? "Inactive" : "Issued") : "-", a.phone || "Not available", t ? pill(S.attendanceStatus(t)) : "-"]; })),
  attendance: () => { const list = S.data.attendance.filter(t => ownsEvent(S.app(t.appId)?.eventId));
    return html`<form class="panel scan" data-form="scan"><h3>${icon("scan")} Record entry or exit</h3><p class="muted">Enter a Work Pass code (first scan checks in, second checks out) or a ticket code (one entry only).</p>
      <div class="scan-row">${field("code","Pass or ticket code",'required placeholder="Enter pass or ticket code"')}<label class="field"><span>Reason, for manual entry only</span><input name="reason" maxlength="150" placeholder="Camera not working"></label><button class="btn btn-primary">Record</button></div><div class="scan-tools"><button type="button" class="btn btn-outline btn-sm" data-action="camera">Scan with camera</button><p class="hint">Camera scanning requires a compatible browser and HTTPS or localhost.</p></div></form>
    ${searchable(["Participant","Shift","Pass","Check-in","Check-out","Status"], list.map(t => [appName(t.appId), appEvent(t.appId).title, ["Completed", "Absent"].includes(t.status) ? "Inactive" : "Issued", t.in||"-", t.out||"-", pill(S.attendanceStatus(t))]))}
    ${panel("Scan log", table(["Time","Result"], S.scanLog().map(l => [l.time, l.text])))}`; },
  payments: () => html`<p class="note">Pay from your own UPI app, verify the recipient's name there, then record it here. Never ask anyone for a UPI PIN or OTP.</p>
    ${searchable(["Participant","Shift","Amount","Pay to","Status","Action"], S.data.payments.filter(p => ownsEvent(S.app(p.appId)?.eventId)).map(p => {
      const done = p.checkedOut ?? S.data.attendance.find(t=>same(t.appId,p.appId))?.status==="Completed";
      return [appName(p.appId), appEvent(p.appId).title, money(p.amount), p.payTo || "Not shared yet", pill(p.status), p.status!=="Pending" ? p.ref || "-" : done ? btn("Mark paid","pay",p.appId,"primary") : "Awaiting check-out"]; }))}`,
  subscription: () => html`<section class="panel credit"><h3>${S.credits()} event credits</h3><p>₹100 buys 3 event credits. Credits are added after verified payment.</p>
    ${S.checkoutEnabled && verification()==="Verified" ? html`<button class="btn btn-primary" data-action="buy-credits">Buy 3 credits for ₹100</button><p class="hint">Credits are granted after verified payment.</p>` : html`<button class="btn btn-primary" disabled>Buy 3 credits for ₹100</button><p class="hint">Checkout requires a verified organizer and enabled payments.</p>`}</section>
    ${panel("Credit history", table(["Date","Details","Change"], S.data.ledger.map(l => [day(l.date), l.text, l.change>0?`+${l.change}`:l.change])))}`
};

/* ---------- Admin ---------- */
const reviewButtons = (action, id) => html`<div class="actions">${btn("Approve",action+"-yes",id,"primary")}${btn("Reject",action+"-no",id)}</div>`;
const admin = {
  dashboard: () => html`${stats([["Events to review",S.data.overview.events,"event-approvals.html"],["Organizers to verify",S.data.overview.organizers,"organizers.html"],["Open complaints",S.data.overview.complaints,"complaints.html"],["Users",S.data.overview.users,"users.html"]])}
    ${panel("Audit log", table(["Time","Action"], S.data.log.slice(0,10).map(l=>[l.time,l.text]), "Admin decisions and scans are recorded here."))}`,
  users: () => searchable(["Name","Role","Status","Action"], S.data.users.map(u => [u.name,u.role,pill(u.status), same(u.id, me().id) ? "Current account" : u.status==="Active" ? btn("Suspend","suspend",u.id) : btn("Reactivate","reactivate",u.id,"primary")])),
  organizers: () => searchable(["Organizer","Contact","Status","Action"], S.data.organizers.map(o => [o.name,o.contact,pill(o.status), o.status==="Pending" ? reviewButtons("org",o.id) : o.note || "-"])),
  "event-approvals": () => searchable(["Event","Organizer","Type","Date","Status","Action"], S.data.events.filter(e=>e.status!=="Draft").sort((a,b)=>(b.status==="Pending Approval")-(a.status==="Pending Approval")).map(e => [e.title,e.organizer,e.type==="work"?"Work-Pay":"Enjoy",day(e.date),pill(e.status),
    e.status==="Pending Approval" ? html`<div class="actions">${btn("Details","view",e.id)}${reviewButtons("event",e.id)}</div>` : btn("Details","view",e.id)])),
  bookings: () => searchable(["Booking","Participant","Event","Tickets","Total","Status"], S.data.bookings.map(b => [`#${b.id}`,b.name,S.event(b.eventId).title,b.qty,money(b.total),pill(b.status)])),
  "work-applications": () => searchable(["Participant","Shift","Applied","Status"], S.data.applications.map(a => [a.name,S.event(a.eventId).title,day(a.date),pill(a.status)])),
  payments: () => searchable(["Participant","Organizer","Amount","Reference","Status"], S.data.payments.map(p => [appName(p.appId),appEvent(p.appId).organizer,money(p.amount),p.ref||"-",pill(p.status)])),
  complaints: () => searchable(["Participant","Shift","Complaint","Evidence","Status","Action"], S.data.complaints.map(c => { const t=S.data.attendance.find(x=>same(x.appId,c.appId)), p=S.data.payments.find(x=>same(x.appId,c.appId));
    return [appName(c.appId), appEvent(c.appId).title, html`<span class="wrap-text">${c.text}</span>`, html`<span class="wrap-text">Attendance: ${c.attendanceStatus || t?.status || "unknown"}. Reference: ${c.reference || p?.ref || "none"}.</span>`, pill(c.status), c.status==="Open" ? btn("Resolve","resolve",c.id,"primary") : c.resolution]; }), "No payment complaints have been raised."),
  subscriptions: () => searchable(["Organizer","Date","Details","Change"], S.data.ledger.map(l => [l.organizer || S.ORG,day(l.date),l.text,l.change>0?`+${l.change}`:l.change]))
};

function profile() {
  const p = S.data.profile[role] || {};
  return html`<form class="panel narrow" data-form="profile"><div class="form-grid">${field("name","Full name","readonly",p.name)}${field("email","Email",'type="email" required',p.email)}
    ${field("phone","Mobile number",'type="tel" required pattern="[6-9][0-9]{9}" maxlength="10"',p.phone)}
    ${role==="participant" ? field("upi","UPI ID (optional)",'pattern="[A-Za-z0-9._\\-]+@[A-Za-z]+" placeholder="name@bank"',p.upi) : ""}</div>
    <p class="hint">Never share banking passwords, card details, UPI PIN or an OTP.</p>
    <div class="form-actions"><button class="btn btn-primary">Save changes</button></div></form>
    ${role==="organizer" ? html`<p>Verification: ${pill(verification())}</p>` : ""}`;
}

/* ---------- App shell ---------- */
const menus = {
  participant:[["dashboard","Overview","grid"],["enjoy-events","Enjoy Events","calendar"],["work-events","Work-Pay Events","work"],["my-tickets","My Tickets","ticket"],["my-applications","My Applications","file"],["work-pass","Work Pass","scan"],["my-attendance","My Attendance","clock"],["payment-history","Payment History","wallet"],["profile","My Profile","user"]],
  organizer:[["dashboard","Overview","grid"],["create-event","Create Event","calendar"],["my-events","My Events","file"],["applications","Applications","users"],["selected-participants","Selected Participants","check"],["attendance","Attendance","scan"],["payments","Payments","wallet"],["subscription","Event Credits","ticket"],["profile","My Profile","user"]],
  admin:[["dashboard","Overview","grid"],["users","Users","users"],["organizers","Organizers","shield"],["event-approvals","Event Approvals","check"],["bookings","Bookings","ticket"],["work-applications","Work Applications","work"],["payments","Payments","wallet"],["complaints","Complaints","file"],["subscriptions","Event Credits","calendar"]]
};
function shell(body) {
  const titles = { "ticket-booking":"Book tickets", "event-details":"Event details", dashboard: role==="admin"?"Platform overview":role==="organizer"?"Organizer workspace":"Your Occasio" };
  const title = titles[file] || menus[role].find(m => m[0]===file)?.[1] || "Occasio";
  const count = S.data.notices.filter(n => n.role===role && !n.read).length;
  const current = { "ticket-booking":"enjoy-events", "event-details":"my-events" }[file] || file;
  const greeting = role === "admin" ? "A clear view of the whole platform." : role === "organizer" ? "Let's make something happen." : "Your next great experience starts here.";
  return html`<a class="skip" href="#main">Skip to content</a><div class="workspace"><aside class="workspace-sidebar" id="workspace-navigation"><div class="workspace-brand">${brand()}<span class="workspace-tag">${role} space</span></div><div class="workspace-profile"><span class="profile-avatar">${(me()?.name || (role==="admin"?"A":role==="organizer"?"O":"G")).slice(0,1).toUpperCase()}</span><span><strong>${me()?.name || role}</strong><small>${role[0].toUpperCase()+role.slice(1)} account</small></span></div><nav class="workspace-nav" aria-label="Workspace navigation">${menus[role].map(([f,t,i]) => html`<a class="${f===current?"active":""}" ${f===current?raw('aria-current="page"'):""} href="${f}.html">${icon(i)}<span>${t}</span>${f===current?html`<i></i>`:""}</a>`)}</nav><div class="sidebar-bottom"><a href="${url("index.html")}">${icon("out")}<span>Back to Occasio</span></a></div></aside>
    <div class="workspace-main"><header class="workspace-topbar"><button class="icon-btn menu-btn" data-action="menu" aria-label="Open menu" aria-expanded="false" aria-controls="workspace-navigation">${icon("menu")}</button><div class="breadcrumb">Occasio <span>/</span> ${role} <span>/</span> <strong>${title}</strong></div><div class="workspace-top-actions"><span class="workspace-date">${new Date().toLocaleDateString("en-IN",{weekday:"short",day:"numeric",month:"short"})}</span><button class="icon-btn notice-btn" data-action="notices" aria-label="${count} notifications">${icon("bell")}${count ? html`<i>${count}</i>` : ""}</button><span class="top-avatar">${(me()?.name || "O").slice(0,1).toUpperCase()}</span><button class="signout-link" data-action="logout">Sign out</button></div></header>
    <main class="workspace-content" id="main"><div class="page-heading"><div><h1>${title}</h1>${file==="dashboard" ? html`<p>${greeting}</p>` : ""}</div>${role==="organizer" && file==="dashboard" ? html`<a class="btn btn-primary" href="create-event.html">＋ Create event</a>` : ""}</div>${body}<footer class="workspace-footer"><span>© ${new Date().getFullYear()} Occasio</span></footer></main></div></div>`;
}

function view() {
  if (page === "not-found") return html`${publicBar()}<main id="main" class="wrap section"><div class="empty"><h1>Page not found</h1><p>The link may be old or mistyped.</p><a class="btn btn-primary" href="index.html">Go to home</a></div></main>${footer()}`;
  if (!role) return file==="login" ? auth("login") : file==="register" ? auth("register") : home();
  if (role==="admin" && file==="login") return auth("admin");
  if (role==="participant") {
    if (file==="enjoy-events") return listing("enjoy");
    if (file==="work-events") return listing("work");
    if (file==="event-details") return detail("enjoy");
    if (file==="job-details") return detail("work");
    if (file==="ticket-booking") return shell(booking());
  }
  if (file==="profile") return shell(profile());
  const pages = { participant, organizer, admin }[role];
  return shell(pages[file] ? pages[file]() : empty("Page not found","Choose a page from the menu."));
}

/* ---------- Dialogs and messages ---------- */
function toast(message, bad = false, inside = false) {
  document.querySelector(".toast")?.remove();
  const t = document.createElement("div"); t.className = "toast" + (bad ? " bad" : ""); t.setAttribute("role", bad ? "alert" : "status"); t.textContent = message;
  (((bad || inside) && document.querySelector("dialog[open]")) || document.body).append(t); setTimeout(() => t.remove(), 4500);
}
function dialog(title, body, onSubmit, submitLabel = "Confirm") {
  const d = document.createElement("dialog");
  d.setAttribute("aria-labelledby", "dialog-heading");
  d.innerHTML = render(html`<form><h2 id="dialog-heading">${title}</h2>${body}<div class="form-actions"><button type="button" class="btn btn-outline" data-close>${onSubmit ? "Cancel" : "Close"}</button>${onSubmit ? html`<button class="btn btn-primary">${submitLabel}</button>` : ""}</div></form>`);
  document.body.append(d);
  d.querySelector("[data-close]").onclick = () => d.close();
  d.querySelector("form").onsubmit = async e => {
    e.preventDefault();
    if (onSubmit && await run(() => onSubmit(Object.fromEntries(new FormData(e.target))))) d.close();
  };
  d.onclose = () => d.remove();
  d.showModal();
}
function paint() { document.getElementById("app").innerHTML = render(view()); closeMenu(); document.body.classList.toggle("is-app", !!document.querySelector(".workspace")); syncForm(); filter(); }
/* Runs a Store action, shows its message and redraws. Returns false if a rule blocked it. */
/* Actions may be plain or async (API calls). A second click is ignored while one is running. */
let busy = false;
async function run(action) {
  if (busy) return false;
  busy = true; document.body.classList.add("busy");
  try { const message = await action(); if (!isPrivate() || me()) paint(); toast(message || "Done.", false, true); return true; }
  catch (error) { toast(error.message, true); return false; }
  finally { busy = false; document.body.classList.remove("busy"); }
}

/* ---------- Sign in, register, one-time code, password reset and page guard (API mode) ---------- */
function safeNext(next, userRole) {   // only role pages of this site, so a login link can never send someone elsewhere
  const m = /^(participant|organizer|admin)\/[a-z-]+\.html(\?[^#]*)?$/.exec(next || "");
  return m && m[1] === userRole ? next : `${userRole}/dashboard.html`;
}
const goHome = () => location.replace(url(S.session ? safeNext(query.get("next"), S.session.role) : "login.html"));
function authSubmit(form, values) {
  const note = document.getElementById("auth-message"), mode = form.dataset.mode;
  note.hidden = true;
  const email = values.email.trim().toLowerCase();
  run(async () => {
    try {
      if (mode === "register") { const message = await S.register({ ...values, email, name: values.name.trim() }); otpDialog(email); return message; }
      await S.login({ email, password: values.password }, mode === "admin");
      goHome(); return "Signed in.";
    } catch (error) {
      if (error.code === "EMAIL_NOT_VERIFIED") { otpDialog(email); return "Please verify your email to continue."; }
      note.hidden = false; note.textContent = error.message; throw error;
    }
  });
}
const otpField = () => field("otp", "6-digit code", 'inputmode="numeric" autocomplete="one-time-code" pattern="[0-9]{6}" maxlength="6" required');
function otpDialog(email) {
  dialog("Verify your email", html`<p>Enter the latest 6-digit code for <strong>${email}</strong>. If it expired or is missing, request a new code below.</p>${otpField()}
    <button class="link-btn" type="button" data-action="resend-otp" data-id="${email}">Send a new code</button>`,
    async v => { await S.verifyOtp(email, v.otp.trim()); setTimeout(() => S.session ? goHome() : location.replace(url("login.html")), 700); return "Email verified."; }, "Verify");
}
const forgotDialog = () => dialog("Reset password", html`<p>Enter your account email. We will send a 6-digit code.</p>${field("email", "Email address", 'type="email" required autocomplete="email"')}`,
  async v => { const email = v.email.trim().toLowerCase(), message = await S.forgotPassword(email); setTimeout(() => resetDialog(email), 100); return message; }, "Send code");
const resetDialog = email => dialog("Choose a new password", html`<p>Enter the code sent to <strong>${email}</strong> and your new password.</p>${otpField()}${field("password", "New password", 'type="password" required minlength="8" autocomplete="new-password"')}`,
  v => S.resetPassword(email, v.otp.trim(), v.password), "Change password");
function guard() {   // keeps signed-out and wrong-role visitors out of private pages
  const user = me(), authPage = (!role && (file === "login" || file === "register")) || (role === "admin" && file === "login");
  if (authPage) return user && !bounced() ? url(`${user.role}/dashboard.html`) : "";
  if (!isPrivate()) return "";
  if (!user) return loginUrl();
  return user.role === role ? "" : url(`${user.role}/dashboard.html`);
}

const policies = {
  privacy:["Privacy","Occasio uses account and event information to provide its services. Never share banking passwords, UPI PIN or an OTP. The full privacy notice must be published by Occasio before launch."],
  terms:["Terms","Organizers pay selected workers directly. Occasio records the workflow, and every event is reviewed before publication. The full terms must be published by Occasio before launch."],
  refunds:["Refunds","Refund eligibility and timing are governed by the published event policy and applicable terms. Check your booking status or contact the organizer for assistance."]
};
function closeMenu(restore = false) {
  const trigger = document.querySelector('.menu-btn[aria-expanded="true"]');
  document.body.classList.remove("menu-open");
  document.querySelectorAll(".menu-btn").forEach(b => b.setAttribute("aria-expanded", "false"));
  if (restore) trigger?.focus();
}
const actions = {
  "add-ticket-category": () => { document.getElementById("ticket-category-rows")?.insertAdjacentHTML("beforeend",render(ticketCategoryRow())); syncForm(); },
  "remove-ticket-category": (id,b) => { b.closest("[data-ticket-row]")?.remove(); syncForm(); },
  menu: (id, b) => {
    if (document.body.classList.contains("menu-open")) closeMenu(true);
    else { document.body.classList.add("menu-open"); b.setAttribute("aria-expanded", "true"); }
  },
  "copy-code": async (code) => {
    try { await navigator.clipboard.writeText(code); toast("Code copied."); }
    catch { toast("Select the code and copy it manually.", true); }
  },
  "retry": () => location.reload(),
  camera: () => openScanner(),
  "buy-credits": () => dialog("Purchase event credits?", html`<p>3 event credits · ₹100</p><p>You will be redirected to the payment provider. Credits appear after verified payment.</p>`,
    async () => { const message = await S.purchaseCredits(); const link = S.takePaymentUrl(); if (link) location.assign(link); return message; }, "Continue to checkout"),

  policy: id => dialog(policies[id][0], html`<p>${policies[id][1]}</p>`),
  forgot: forgotDialog,
  "show-password": (id, b) => { const i = b.closest("form").elements.password; i.type = i.type === "password" ? "text" : "password"; b.textContent = i.type === "password" ? "Show password" : "Hide password"; },
  "clear-filters": () => { document.querySelectorAll(".filters input,.filters select").forEach(x => x.value = x.id === "f-sort" ? "date" : ""); filter(); },
  status: (id, b) => { b.parentElement.querySelectorAll("button").forEach(x => x.setAttribute("aria-pressed", x === b)); filterTable(b.closest(".list")); },
  "cancel-event": id => dialog("Cancel this event?", html`<p>Tickets become invalid and people are notified. This cannot be undone.</p>${area("reason","Reason","required")}`, v => S.cancelEvent(id, v.reason), "Cancel event"),
  suspend: id => dialog("Suspend user?", html`<p>${S.data.users.find(u => same(u.id, id))?.name ?? "This user"} will not be able to book or apply.</p>`, () => S.setUserStatus(id, "Suspended"), "Suspend"),
  reactivate: id => run(() => S.setUserStatus(id, "Active")),
  notices: () => { const list = S.data.notices.filter(n => n.role === role); S.markRead()
      .then(() => document.querySelector("[data-action=notices] i")?.remove())
      .catch(() => toast("Notifications could not be marked as read.", true));
    dialog("Notifications", list.length ? html`<ul class="notices">${list.slice(0,10).map(n => html`<li>${n.text}</li>`)}</ul>` : html`<p>No notifications.</p>`); },
  withdraw: id => dialog("Withdraw application?", html`<p>You cannot apply again for this shift.</p>`, () => S.withdraw(id), "Withdraw"),
  accept: id => run(() => S.decide(id, "Accepted")),
  reject: id => dialog("Reject application?", html`<p>${appName(id)} will see the decision.</p>`, () => S.decide(id, "Rejected"), "Reject"),
  complain: id => dialog("Report a payment problem", html`${area("text","What happened?",'required minlength="10" maxlength="500"')}<p class="hint">Do not include a UPI PIN or OTP.</p>`, v => S.complain(id, v.text), "Send complaint"),
  pay: id => dialog("Mark as paid", html`<p>Confirm you have sent ${money(S.data.payments.find(p=>same(p.appId,id))?.amount ?? 0)} to ${appName(id)} from your UPI app.</p>${field("ref","Transaction reference",'required maxlength="160"')}`, v => S.markPaid(id, v.ref), "Mark as paid"),
  resolve: id => dialog("Resolve complaint", html`<label class="field"><span>Payment outcome</span><select name="outcome"><option value="Pending">Still unpaid (back to Pending)</option><option value="Paid">Paid (organizer-reported)</option><option value="Cancelled">Cancelled</option></select></label>${area("note","Resolution note","required")}`, v => S.resolve(id, v.outcome, v.note), "Resolve"),
  view: id => { const e = S.event(id); dialog(e.title, html`<p>${e.description}</p>${facts([["Organizer",e.organizer],["Date",`${day(e.date)}, ${clock(e.time)}`],["Venue",`${e.venue}, ${e.city}`],[e.type==="work"?"Pay per person":"Ticket price",money(e.price)],["Capacity",e.capacity]])}`); },
  "event-yes": id => dialog("Approve this event?", area("note","Note (optional)"), v => S.review(id, "Approved", v.note), "Approve"),
  "event-no": id => dialog("Reject this event", area("note","Reason shown to the organizer","required"), v => S.review(id, "Rejected", v.note), "Reject"),
  "org-yes": id => run(() => S.verify(id, "Verified", "")),
  "org-no": id => dialog("Reject organizer", area("note","Reason","required"), v => S.verify(id, "Rejected", v.note), "Reject"),
  logout: () => run(async () => { await S.logout(); location.replace(url(role === "admin" ? "admin/login.html" : "login.html")); return "Signed out."; }),
  "resend-otp": async (email, b) => {
    if (b.disabled) return;
    b.disabled = true;
    try {
      toast(await S.resendOtp(email), false, true);
      setTimeout(() => { b.disabled = false; }, 60000);
    } catch (error) {
      // The server enforces the remaining cooldown. A failed request starts no new one.
      b.disabled = false;
      toast(error.message, true);
    }
  }
};

async function openScanner() {
  if (!window.isSecureContext || !navigator.mediaDevices?.getUserMedia || !window.OccasioQR) {
    dialog("Camera unavailable", html`<p>Camera scanning requires HTTPS or localhost and a browser with camera support. Enter the pass or ticket code manually, with a reason.</p>`);
    return;
  }
  let stream, frame, closed = false, scanning = false;
  const d = document.createElement("dialog");
  d.setAttribute("aria-label","Scan QR code");
  d.innerHTML = '<h2>Scan QR code</h2><video class="scanner-video" playsinline muted autoplay></video><p role="status" class="muted">Allow camera access and hold the QR code in view.</p><button class="btn btn-outline" type="button">Close camera</button>';
  document.body.append(d);
  const video = d.querySelector("video"), status = d.querySelector("p");
  const clean = () => { closed = true; cancelAnimationFrame(frame); stream?.getTracks().forEach(t => t.stop()); d.remove(); };
  d.onclose = clean; d.querySelector("button").onclick = () => d.close(); d.showModal();
  try {
    const readCode = await window.OccasioQR.createReader();
    if (closed) return;
    stream = await navigator.mediaDevices.getUserMedia({ video:{ facingMode:{ideal:"environment"} },audio:false });
    if (closed) { stream.getTracks().forEach(t => t.stop()); return; }
    video.srcObject = stream; await video.play();
    let lastRead = -Infinity;
    const tick = async now => {
      if (closed || scanning) return;
      if (video.readyState < 2 || now - lastRead < 120) {
        frame = requestAnimationFrame(tick);
        return;
      }
      lastRead = now;
      scanning = true;
      try {
        const code = await readCode(video);
        if (closed) return;
        if (code) {
          const input = document.querySelector('[data-form="scan"] [name="code"]');
          if (input) { input.value = code; input.dataset.cameraCode = input.value; input.focus(); }
          d.close(); input?.focus(); toast("QR captured. Click Record to verify entry."); return;
        }
      } catch { status.textContent = "Could not read the QR. Try better lighting or manual entry."; }
      finally { scanning = false; }
      if (!closed) frame = requestAnimationFrame(tick);
    };
    frame = requestAnimationFrame(tick);
  } catch (error) {
    const messages = {
      NotAllowedError: "Camera permission was denied. Allow camera access in site settings, close this dialog and try again.",
      NotFoundError: "No camera was found. Connect a camera and try again.",
      NotReadableError: "Close other apps using the camera and try again."
    };
    status.textContent = messages[error.name] || "Camera unavailable. Close this dialog and try again.";
    stream?.getTracks().forEach(t => t.stop());
  }
}

/* ---------- Events ---------- */
function filter() {
  const value = id => (document.getElementById(id)?.value || "").trim().toLowerCase();
  const results = document.getElementById("results");
  if (!results) return;
  const sort = value("f-sort");
  [...results.children].sort((a,b) => sort === "low" ? a.dataset.price - b.dataset.price : sort === "high" ? b.dataset.price - a.dataset.price : a.dataset.date.localeCompare(b.dataset.date))
    .forEach(c => results.append(c));
  let shown = 0;
  results.querySelectorAll(".card").forEach(c => {
    c.hidden = !(c.dataset.text.includes(value("f-text")) && c.dataset.place.includes(value("f-place").split(",")[0]) && (!value("f-date") || c.dataset.date === value("f-date")) && (!value("f-category") || c.dataset.category.toLowerCase() === value("f-category")));
    if (!c.hidden) shown++;
  });
  document.getElementById("no-results").hidden = shown > 0;
  document.getElementById("result-count").textContent = `${shown} ${shown===1 ? "result" : "results"}`;
}
/* Shows Work-Pay fields only for Work-Pay events and keeps totals current. */
function syncForm() {
  const type = document.getElementById("event-type")?.value;
  if (type) {
    document.querySelectorAll("[data-only]").forEach(x => {
      x.hidden = x.dataset.only !== type;
      x.querySelectorAll("input,select,button").forEach(control => control.disabled = x.hidden);
    });
    const form = document.querySelector('[data-form="event"]');
    const categories = type === "enjoy" ? ticketCategoriesFrom(form) : [];
    const capacity = document.getElementById("capacity"), price = document.getElementById("price");
    price.min = type === "work" ? "0.01" : "0";
    capacity.readOnly = price.readOnly = categories.length > 0;
    if (categories.length) { capacity.value = categories.reduce((n,c)=>n+c.capacity,0); price.value = Math.min(...categories.map(c=>c.price)); }

    document.getElementById("budget-ok").required = type === "work";
    document.querySelector('[name="hours"]').required = type === "work";
    document.getElementById("budget").textContent = money(document.getElementById("capacity").value * document.getElementById("price").value);
  }
  const qty = document.getElementById("qty");
  if (qty) {
    const selected = document.getElementById("ticket-category")?.selectedOptions[0];
    if (selected) { qty.form.dataset.price = selected.dataset.price; qty.max = Math.min(6,Number(selected.dataset.left)); }
    if (Number(qty.value) > Number(qty.max)) qty.value = qty.max;
    const price = Number(qty.form.dataset.price);
    const checkout = qty.form.querySelector(".btn-primary");
    checkout.disabled = price > 0 && !S.checkoutEnabled;
    checkout.textContent = checkout.disabled ? "Paid checkout unavailable" : price ? "Continue to checkout" : "Confirm free booking";
    document.getElementById("unit-price").textContent = money(price);
    document.getElementById("total").textContent = money(Math.max(0, Number(qty.value)) * price);
  }
}
document.addEventListener("click", e => {
  const b = e.target.closest("[data-action]");
  if (b) actions[b.dataset.action]?.(b.dataset.id, b);
});
document.addEventListener("change", () => syncForm());
document.addEventListener("input", e => {
  syncForm(); filter();
  if (e.target.id === "table-filter") filterTable(e.target.closest(".list"));
});
function filterTable(list) {
  const q = list.querySelector("#table-filter").value.toLowerCase();
  const status = list.querySelector('[aria-pressed="true"]')?.dataset.id || "";
  const column = [...list.querySelectorAll("th")].findIndex(th => th.textContent === "Status");
  let shown = 0;
  list.querySelectorAll("tbody tr").forEach(r => {
    r.hidden = !r.textContent.toLowerCase().includes(q) || (!!status && r.cells[column].textContent.trim() !== status);
    if (!r.hidden) shown++;
  });
  list.querySelector("[data-none]").hidden = shown > 0;
}
document.addEventListener("keydown", e => { if (e.key === "Escape") closeMenu(true); });
document.addEventListener("click", e => { if (!e.target.closest(".sidebar, .workspace-sidebar, .navlinks, .menu-btn")) closeMenu(); });
document.addEventListener("submit", e => {
  const form = e.target, kind = form.dataset.form;
  if (form.id === "home-search") {
    e.preventDefault();
    const values = Object.fromEntries(new FormData(form));
    const target = values.type === "work" ? "work-events" : "enjoy-events"; delete values.type;
    location.href = `participant/${target}.html?${new URLSearchParams(Object.entries(values).filter(([,v]) => v))}`;
    return;
  }
  if (!kind) return;
  e.preventDefault();
  const values = Object.fromEntries(new FormData(form));
  if (kind === "auth") authSubmit(form, values);   // passwords are never logged or stored here
  if (kind === "apply") run(() => S.apply(form.dataset.id, values.skills.trim()));
  if (kind === "book") run(() => S.book(form.dataset.id, values.qty, values.categoryId)).then(done => { if (!done) return; const pay = S.takePaymentUrl(); location.assign(API.paymentLink(pay) || "my-tickets.html"); });   // follow only an https payment link
  if (kind === "scan") {
    const captured = form.elements.code.dataset.cameraCode === values.code;
    if (!captured && !values.reason.trim()) { toast("Enter a reason for manual code entry.",true); form.elements.reason.focus(); return; }
    run(async () => {
      try {
        return await S.scan(values.code, captured ? "" : values.reason.trim());
      } catch (error) {
        if (error.status === 409) paint();
        throw error;
      }
    });
  }
  if (kind === "profile") run(async () => {
    const result = await S.saveProfile(role, values);
    if (result.verify) otpDialog(result.verify);
    return result.message;
  });
  if (kind === "event") {
    const submit = e.submitter?.value === "submit"; delete values.intent; delete values.budgetOk;
    if (values.type === "work") delete values.category;
    else {
      delete values.hours;
      const categories = ticketCategoriesFrom(form);
      if (categories.length) {
        if (categories.some(c => !c.name || !Number.isFinite(c.price) || c.price < 0 || !Number.isInteger(c.capacity) || c.capacity < 1)) { toast("Enter a valid name, price and capacity for each ticket category.",true); return; }
        if (new Set(categories.map(c=>c.name.toLowerCase())).size !== categories.length) { toast("Ticket category names must be unique.",true); return; }
        values.ticketCategories = categories;
      }
      else if (form.dataset.id && S.event(form.dataset.id)?.ticketCategories?.length) values.ticketCategories = [];
    }
    if (!values.imageUrl) delete values.imageUrl;

    run(async () => { try { return await S.saveEvent(values, submit, form.dataset.id); } catch (error) { if (error.savedId != null) form.dataset.id = error.savedId; throw error; } }).then(done => done && setTimeout(() => location.href = "my-events.html", 1200));
  }
});
window.addEventListener("pageshow", e => { if (e.persisted) location.reload(); });
/* A 401 sends the user to sign in once. The 10-second guard stops a redirect loop if the backend answers 401 while the session is valid. */
const bounced = () => { try { return Date.now() - Number(sessionStorage.getItem("occasio-bounce")) < 10000; } catch { return false; } };
API.onUnauthorized = () => {
  if (!isPrivate() || bounced()) return;
  try { sessionStorage.setItem("occasio-bounce", String(Date.now())); } catch { /* storage blocked */ }
  location.replace(loginUrl());
};
const boot = document.querySelector("#app .boot-screen p");
if (boot) boot.setAttribute("role", "status");
const slowStart = setTimeout(() => {
  if (boot?.isConnected) boot.textContent = "Connecting to Occasio? The server may be waking up. This can take up to 90 seconds.";
}, 3000);
S.load({ role, file }).finally(() => clearTimeout(slowStart)).then(() => {
  const to = guard();
  if (to) return location.replace(to);
  paint();
  if (location.hash) document.getElementById(location.hash.slice(1))?.scrollIntoView();
}).catch(error => {
  document.getElementById("app").innerHTML = render(html`<div class="boot-screen"><p>We could not connect to Occasio services. ${error.message}</p><button class="btn btn-primary" data-action="retry">Try again</button><a href="${url("login.html")}">Sign in</a><a href="${url("index.html")}">Back to home</a></div>`);
});
})();
