const assert = require("node:assert/strict");
const test = require("node:test");
global.window = {location: {hostname: "localhost"}};
const storage = new Map();
global.sessionStorage = {getItem: k => storage.get(k), setItem: (k,v) => storage.set(k,v), removeItem: k => storage.delete(k)};
require("./assets/js/api.js");
require("./assets/js/store.js");
const api = window.OccasioAPI;
test("anonymous homepage and role dashboards", async () => {
  let role;
  const paths = [];
  global.fetch = async url => {
    const path = new URL(url).pathname.slice(4);
    paths.push(path);
    return Response.json(path === "/auth/me" ? {id:1,role} :
      path === "/admin/overview" ? {users:7,events:2,organizers:1,complaints:0,auditLog:[]} : []);
  };
  await window.Store.load({file:"index"});
  assert.deepEqual(paths, ["/events"]);
  api.setToken("fixture");
  for (role of ["participant","organizer","admin"]) {
    paths.length = 0;
    await window.Store.load({role,file:"dashboard"});
    assert.equal(window.Store.session.role, role);
    assert.ok(paths.includes("/notifications"));
    assert.ok(paths.some(p => p.startsWith("/"+role+"/")));
    if (role === "admin") {
      assert.equal(window.Store.data.overview.users,7);
      assert.deepEqual(paths, ["/auth/me","/admin/overview","/notifications"]);
    }
  }
});
test("legacy admin API fallback only on missing overview", async () => {
  let status = 404;
  global.fetch = async url => {
    if (url.endsWith("/auth/me")) return Response.json({id:1,role:"ADMIN"});
    if (url.endsWith("/admin/overview")) return Response.json({}, {status});
    return Response.json([{status:"OPEN"}]);
  };
  const load = () => window.Store.load({role:"admin", file:"dashboard"});
  await load();
  assert.equal(window.Store.data.overview.complaints,1);
  status = 403;
  await assert.rejects(load(), {status:403});
});
test("concurrent auth submissions are suppressed and release after failure", async () => {
  for (const path of ["register","resend-otp","forgot-password","verify-otp","reset-password"]) {
    let calls = 0;
    global.fetch = async () => { calls++; throw new Error(); };
    const post = () => api.post("/auth/"+path);
    await Promise.all([assert.rejects(post(), {code:"NETWORK"}), assert.rejects(post(), {code:"IN_PROGRESS"})]);
    assert.equal(calls,1);
    await assert.rejects(post(), {code:"NETWORK"});
    assert.equal(calls,2);
  }
});
