const API = "";
const token = () => localStorage.getItem("linklite_token");
const headers = () => ({
  "Content-Type": "application/json",
  ...(token() ? { Authorization: "Bearer " + token() } : {}),
});
async function api(path, opts = {}) {
  const r = await fetch(API + path, {
    ...opts,
    headers: { ...headers(), ...(opts.headers || {}) },
  });
  if (r.status === 204) return null;
  const type = r.headers.get("content-type") || "";
  const data = type.includes("application/json")
    ? await r.json()
    : await r.blob();
  if (!r.ok) throw new Error(data.error || "Request failed");
  return data;
}
function showMessage(id, msg) {
  const el = document.getElementById(id);
  if (el) el.textContent = msg;
}
function date(v) {
  return v ? new Date(v).toLocaleDateString() : "Never";
}
function dateTimeLocal(v) {
  if (!v) return "";
  const d = new Date(v);
  const local = new Date(d.getTime() - d.getTimezoneOffset() * 60000);
  return local.toISOString().slice(0, 16);
}
function notify(message, kind = "success") {
  const toast = document.getElementById("toast");
  if (!toast) { alert(message); return; }
  toast.textContent = message;
  toast.className = `toast ${kind}`;
  toast.classList.remove("hidden");
  clearTimeout(window.linkLiteToastTimer);
  window.linkLiteToastTimer = setTimeout(() => toast.classList.add("hidden"), 3200);
}
const sf = document.getElementById("shortenForm");
if (sf)
  sf.addEventListener("submit", async (e) => {
    e.preventDefault();
    const out = document.getElementById("result");
    out.classList.remove("hidden");
    out.textContent = "Creating your link…";
    try {
      const data = await api("/api/urls", {
        method: "POST",
        body: JSON.stringify({
          originalUrl: document.getElementById("longUrl").value,
          alias: document.getElementById("alias").value || null,
          expiresAt: document.getElementById("expiresAt").value
            ? new Date(document.getElementById("expiresAt").value).toISOString()
            : null,
        }),
      });
      out.innerHTML = `Your short link: <a href="${data.shortUrl}" target="_blank" rel="noopener">${data.shortUrl}</a> <button class="action" id="copyPublic">Copy</button>`;
      document.getElementById("copyPublic").onclick = () =>
        navigator.clipboard.writeText(data.shortUrl);
    } catch (err) {
      out.textContent = err.message;
    }
  });
const lf = document.getElementById("loginForm");
if (lf)
  lf.addEventListener("submit", async (e) => {
    e.preventDefault();
    try {
      const d = await api("/api/auth/login", {
        method: "POST",
        body: JSON.stringify({
          email: document.getElementById("email").value,
          password: document.getElementById("password").value,
        }),
      });
      localStorage.setItem("linklite_token", d.token);
      localStorage.setItem("linklite_name", d.name);
      location.href = "/dashboard.html";
    } catch (err) {
      showMessage("message", err.message);
    }
  });
const rf = document.getElementById("registerForm");
if (rf)
  rf.addEventListener("submit", async (e) => {
    e.preventDefault();
    if (
      document.getElementById("password").value !==
      document.getElementById("confirmPassword").value
    ) {
      showMessage("message", "Passwords do not match");
      return;
    }
    try {
      const d = await api("/api/auth/register", {
        method: "POST",
        body: JSON.stringify({
          name: document.getElementById("name").value,
          email: document.getElementById("email").value,
          password: document.getElementById("password").value,
        }),
      });
      localStorage.setItem("linklite_token", d.token);
      localStorage.setItem("linklite_name", d.name);
      location.href = "/dashboard.html";
    } catch (err) {
      showMessage("message", err.message);
    }
  });
const rows = document.getElementById("urlRows");
let cached = [];
async function loadDashboard() {
  if (!token()) {
    location.href = "/login.html";
    return;
  }
  document.getElementById("welcome").textContent =
    "Hi, " + (localStorage.getItem("linklite_name") || "there");
  try {
    const [summary, links] = await Promise.all([
      api("/api/dashboard/summary"),
      api("/api/urls"),
    ]);
    cached = links;
    for (const [id, key] of [
      ["totalUrls", "totalUrls"],
      ["totalClicks", "totalClicks"],
      ["activeLinks", "activeLinks"],
      ["inactiveLinks", "inactiveOrExpired"],
    ])
      document.getElementById(id).textContent = summary[key];
    renderRows(links);
  } catch (e) {
    rows.innerHTML = `<tr><td colspan="5" class="empty">${e.message}</td></tr>`;
  }
}
function renderRows(list) {
  if (!list.length) {
    rows.innerHTML = "";
    document.getElementById("emptyState").classList.remove("hidden");
    return;
  }
  document.getElementById("emptyState").classList.add("hidden");
  rows.innerHTML = list.map((x) => {
    const statusAction = x.status === "EXPIRED"
      ? `<button class="action action-primary" data-act="reactivate" data-id="${x.id}">Reactivate</button>`
      : `<button class="action" data-act="toggle" data-id="${x.id}">${x.status === "ACTIVE" ? "Disable" : "Enable"}</button>`;
    return `<tr>
      <td><a href="${x.shortUrl}" target="_blank" rel="noopener">${escapeHtml(x.shortUrl)}</a><span class="suburl" title="${escapeHtml(x.originalUrl)}">${escapeHtml(x.originalUrl)}</span></td>
      <td>${date(x.createdAt)}</td>
      <td>${x.expiresAt ? date(x.expiresAt) : "Never"}</td>
      <td><strong class="click-count">${x.totalClicks}</strong></td>
      <td><span class="pill ${x.status}">${x.status}</span></td>
      <td><div class="actions"><button class="action" data-act="copy" data-id="${x.id}">Copy</button><button class="action" data-act="analytics" data-id="${x.id}">Stats</button><button class="action" data-act="qr" data-id="${x.id}">QR</button>${statusAction}<button class="action danger" data-act="delete" data-id="${x.id}">Delete</button></div></td>
    </tr>`;
  }).join("");
}
function escapeHtml(s) {
  return String(s).replace(
    /[&<>"']/g,
    (c) =>
      ({ "&": "&amp;", "<": "&lt;", ">": "&gt;", '"': "&quot;", "'": "&#39;" })[
        c
      ],
  );
}
if (rows) {
  loadDashboard();
  document.getElementById("logout").onclick = () => {
    localStorage.removeItem("linklite_token");
    localStorage.removeItem("linklite_name");
    location.href = "/";
  };
  document.getElementById("newLinkBtn").onclick = () =>
    document.getElementById("createPanel").classList.toggle("hidden");
  document.getElementById("cancelCreate").onclick = () =>
    document.getElementById("createPanel").classList.add("hidden");
  document.getElementById("createForm").onsubmit = async (e) => {
    e.preventDefault();
    try {
      await api("/api/urls", {
        method: "POST",
        body: JSON.stringify({
          originalUrl: document.getElementById("newUrl").value,
          alias: document.getElementById("newAlias").value || null,
          expiresAt: document.getElementById("newExpiry").value
            ? new Date(document.getElementById("newExpiry").value).toISOString()
            : null,
        }),
      });
      e.target.reset();
      document.getElementById("createPanel").classList.add("hidden");
      loadDashboard();
    } catch (err) {
      showMessage("createMessage", err.message);
    }
  };
  document.getElementById("search").oninput = (e) =>
    renderRows(
      cached.filter((x) =>
        (x.originalUrl + x.shortUrl + x.status)
          .toLowerCase()
          .includes(e.target.value.toLowerCase()),
      ),
    );
  rows.onclick = async (e) => {
    const b = e.target.closest("button[data-act]");
    if (!b) return;
    const x = cached.find((v) => v.id === b.dataset.id);
    try {
      if (b.dataset.act === "copy") {
        await navigator.clipboard.writeText(x.shortUrl);
        notify("Short link copied to clipboard");
      }
      if (
        b.dataset.act === "delete" &&
        confirm("Delete this short link and its click history?")
      ) {
        await api("/api/urls/" + x.id, { method: "DELETE" });
        notify("Link deleted");
        loadDashboard();
      }
      if (b.dataset.act === "reactivate") {
        const modal = document.getElementById("reactivateModal");
        document.getElementById("reactivateLinkId").value = x.id;
        document.getElementById("reactivateShortUrl").textContent = x.shortUrl;
        document.getElementById("reactivateExpiry").value = "";
        document.getElementById("reactivateNoExpiry").checked = false;
        document.getElementById("reactivateExpiry").disabled = false;
        document.getElementById("reactivateMessage").textContent = "";
        modal.classList.remove("hidden");
        document.getElementById("reactivateExpiry").focus();
      }
      if (b.dataset.act === "toggle") {
        await api("/api/urls/" + x.id + "/status", {
          method: "PATCH",
          body: JSON.stringify({ active: x.status !== "ACTIVE" }),
        });
        notify(x.status === "ACTIVE" ? "Link disabled" : "Link enabled");
        loadDashboard();
      }
      if (b.dataset.act === "analytics") await openAnalytics(x, false);
      if (b.dataset.act === "qr") await openAnalytics(x, true);
    } catch (err) {
      alert(err.message);
    }
  };
  document.getElementById("closeModal").onclick = () =>
    document.getElementById("modal").classList.add("hidden");
  document.getElementById("modal").onclick = (e) => {
    if (e.target.id === "modal") e.currentTarget.classList.add("hidden");
  };
}
const reactivateForm = document.getElementById("reactivateForm");
if (reactivateForm) {
  const expiryInput = document.getElementById("reactivateExpiry");
  const noExpiry = document.getElementById("reactivateNoExpiry");
  const now = new Date();
  now.setMinutes(now.getMinutes() - now.getTimezoneOffset());
  expiryInput.min = now.toISOString().slice(0, 16);
  noExpiry.addEventListener("change", () => {
    expiryInput.disabled = noExpiry.checked;
    if (noExpiry.checked) expiryInput.value = "";
  });
  document.getElementById("closeReactivate").onclick = () =>
    document.getElementById("reactivateModal").classList.add("hidden");
  document.getElementById("cancelReactivate").onclick = () =>
    document.getElementById("reactivateModal").classList.add("hidden");
  document.getElementById("reactivateModal").onclick = (e) => {
    if (e.target.id === "reactivateModal") e.currentTarget.classList.add("hidden");
  };
  reactivateForm.addEventListener("submit", async (e) => {
    e.preventDefault();
    const id = document.getElementById("reactivateLinkId").value;
    const message = document.getElementById("reactivateMessage");
    if (!noExpiry.checked && !expiryInput.value) {
      message.textContent = "Choose a future expiration date or select No expiration.";
      return;
    }
    const expiresAt = noExpiry.checked ? null : new Date(expiryInput.value).toISOString();
    const submit = document.getElementById("confirmReactivate");
    submit.disabled = true;
    submit.textContent = "Reactivating…";
    message.textContent = "";
    try {
      await api(`/api/urls/${id}/reactivate`, {
        method: "PATCH",
        body: JSON.stringify({ expiresAt }),
      });
      document.getElementById("reactivateModal").classList.add("hidden");
      notify("Your short link is active again. Its URL and click history are unchanged.");
      await loadDashboard();
    } catch (err) {
      message.textContent = err.message;
    } finally {
      submit.disabled = false;
      submit.textContent = "Reactivate link";
    }
  });
}
async function openAnalytics(x, qr) {
  const m = document.getElementById("modal");
  m.classList.remove("hidden");
  document.getElementById("modalUrl").textContent = x.shortUrl;
  const d = await api("/api/urls/" + x.id + "/analytics");
  document.getElementById("modalClicks").textContent = d.totalClicks;
  const days = Object.entries(d.daily);
  const max = Math.max(1, ...days.map((v) => v[1]));
  document.getElementById("dailyStats").innerHTML = days.length
    ? days
        .slice(-14)
        .map(
          ([day, n]) =>
            `<div class="bar" title="${day}: ${n}" style="height:${Math.max(5, (n / max) * 85)}px"><small>${day.slice(5)}</small></div>`,
        )
        .join("")
    : '<span class="muted">No click data yet.</span>';
  document.getElementById("deviceStats").textContent =
    Object.entries(d.devices)
      .map(([k, v]) => `${k}: ${v}`)
      .join(" · ") || "No device data";
  const img = document.getElementById("qrImage"),
    link = document.getElementById("qrDownload");
  if (qr) {
    const blob = await api("/api/urls/" + x.id + "/qr");
    const url = URL.createObjectURL(blob);
    img.src = url;
    img.classList.remove("hidden");
    link.href = url;
    link.classList.remove("hidden");
  } else {
    img.classList.add("hidden");
    link.classList.add("hidden");
  }
}
