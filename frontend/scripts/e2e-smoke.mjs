#!/usr/bin/env node
/**
 * SIMMEN Fullstack Automated E2E Smoke Suite
 * Verifies SSR storefront, search/catalog, guest->user cart merge,
 * checkout & cancel flow, revalidation auth guard, and admin CRUD + cache purge.
 */

const BASE_URL = (process.env.E2E_BASE_URL || "http://localhost:3001").replace(
  /\/+$/,
  ""
);

function assert(condition, message) {
  if (!condition) {
    throw new Error(`ASSERTION FAILED: ${message}`);
  }
}

class CookieClient {
  constructor(baseUrl) {
    this.baseUrl = baseUrl;
    this.cookies = new Map();
    this.csrf = null;
  }

  _storeCookies(headers) {
    const rawList =
      typeof headers.getSetCookie === "function"
        ? headers.getSetCookie()
        : headers.get("set-cookie")
          ? [headers.get("set-cookie")]
          : [];
    for (const raw of rawList) {
      if (!raw) continue;
      const firstPart = raw.split(";")[0];
      const eqIdx = firstPart.indexOf("=");
      if (eqIdx <= 0) continue;
      const name = firstPart.slice(0, eqIdx).trim();
      const val = firstPart.slice(eqIdx + 1).trim();
      if (val === "") {
        this.cookies.delete(name);
      } else {
        this.cookies.set(name, val);
      }
    }
  }

  _cookieHeader() {
    if (this.cookies.size === 0) return "";
    return Array.from(this.cookies.entries())
      .map(([k, v]) => `${k}=${v}`)
      .join("; ");
  }

  async ensureCsrf(force = false) {
    if (this.csrf && !force) return this.csrf;
    const res = await this.rawFetch("/api/v1/auth/csrf", { method: "GET" });
    assert(res.ok, `CSRF fetch failed (${res.status})`);
    const json = await res.json();
    assert(json?.data?.token, "Missing CSRF token in /api/v1/auth/csrf");
    this.csrf = {
      headerName: json.data.headerName || "X-CSRF-TOKEN",
      token: json.data.token,
    };
    return this.csrf;
  }

  async rawFetch(path, init = {}) {
    const headers = new Headers(init.headers || {});
    const cookie = this._cookieHeader();
    if (cookie) {
      headers.set("Cookie", cookie);
    }
    const res = await fetch(`${this.baseUrl}${path}`, {
      ...init,
      headers,
      redirect: "manual",
    });
    this._storeCookies(res.headers);
    return res;
  }

  async fetchJson(path, init = {}, retryOnCsrf = true) {
    const method = (init.method || "GET").toUpperCase();
    const mutating = ["POST", "PUT", "PATCH", "DELETE"].includes(method);
    const headers = new Headers(init.headers || {});
    if (!headers.has("Accept")) headers.set("Accept", "application/json");
    if (mutating && !headers.has("X-CSRF-TOKEN")) {
      const csrf = await this.ensureCsrf(false);
      headers.set(csrf.headerName, csrf.token);
    }
    const res = await this.rawFetch(path, { ...init, headers });
    if (res.status === 403 && mutating && retryOnCsrf) {
      this.csrf = null;
      const csrf = await this.ensureCsrf(true);
      const retryHeaders = new Headers(init.headers || {});
      if (!retryHeaders.has("Accept"))
        retryHeaders.set("Accept", "application/json");
      retryHeaders.set(csrf.headerName, csrf.token);
      const retryRes = await this.rawFetch(path, {
        ...init,
        headers: retryHeaders,
      });
      const text = await retryRes.text();
      return {
        status: retryRes.status,
        ok: retryRes.ok,
        data: text ? safeJsonParse(text) : null,
      };
    }
    const text = await res.text();
    return {
      status: res.status,
      ok: res.ok,
      data: text ? safeJsonParse(text) : null,
    };
  }
}

function safeJsonParse(text) {
  try {
    return JSON.parse(text);
  } catch {
    return { raw: text };
  }
}

async function step(name, fn) {
  const started = Date.now();
  await fn();
  console.log(`PASS [${Date.now() - started}ms] ${name}`);
}

async function main() {
  console.log(`SIMMEN E2E Smoke Suite against ${BASE_URL}`);

  // 1. Health & Public SSR Storefront
  await step("Health readiness, X-Request-Id & Public SSR routes", async () => {
    const reqId = "smoke-req-f84";
    const healthRes = await fetch(`${BASE_URL}/api/health?strict=true`, {
      headers: { "X-Request-Id": reqId },
    });
    assert(healthRes.status === 200, `/api/health?strict=true returned ${healthRes.status}`);
    assert(
      healthRes.headers.get("x-request-id") === reqId,
      `Expected echoed X-Request-Id=${reqId}, got ${healthRes.headers.get("x-request-id")}`
    );
    const health = await healthRes.json();
    assert(health.status === "UP", `Expected health status UP, got ${health.status}`);
    assert(health.backend === "UP", `Expected backend UP, got ${health.backend}`);
    assert(
      typeof health.checks?.backend?.latencyMs === "number",
      "Expected numeric checks.backend.latencyMs"
    );

    const publicRoutes = [
      "/",
      "/products",
      "/vouchers",
      "/wishlist",
      "/showrooms",
      "/about",
      "/policies",
      "/faq",
      "/track-order",
      "/login?error=expired",
      "/login?error=locked",
    ];
    for (const route of publicRoutes) {
      const res = await fetch(`${BASE_URL}${route}`);
      assert(res.status === 200, `SSR ${route} returned ${res.status}`);
      const html = await res.text();
      assert(html.length > 500, `SSR ${route} returned suspiciously short HTML`);
      assert(
        !html.includes("__next_error__"),
        `SSR ${route} rendered Next.js error boundary`
      );
    }
  });

  // 1b. SEO Assets: Manifest, Brand Icons, OG Image & Paginated Sitemap
  await step("SEO metadata, manifest, icons, OG image & sitemap", async () => {
    const manifestRes = await fetch(`${BASE_URL}/manifest.webmanifest`);
    assert(manifestRes.status === 200, `/manifest.webmanifest returned ${manifestRes.status}`);
    const manifest = await manifestRes.json();
    assert(manifest.short_name === "SIMMEN", `Unexpected manifest short_name: ${manifest.short_name}`);
    assert(manifest.theme_color === "#b8924a", `Unexpected manifest theme_color: ${manifest.theme_color}`);
    const iconSrcs = (manifest.icons || []).map((ic) => ic.src);
    assert(
      iconSrcs.includes("/icon") && iconSrcs.includes("/apple-icon"),
      `Manifest icons missing /icon or /apple-icon: ${JSON.stringify(iconSrcs)}`
    );

    const pngChecks = [
      { path: "/opengraph-image", minBytes: 1000 },
      { path: "/icon", minBytes: 100 },
      { path: "/apple-icon", minBytes: 500 },
    ];
    for (const check of pngChecks) {
      const res = await fetch(`${BASE_URL}${check.path}`);
      assert(res.status === 200, `${check.path} returned ${res.status}`);
      const ctype = res.headers.get("content-type") || "";
      assert(ctype.includes("image/png"), `${check.path} unexpected Content-Type: ${ctype}`);
      const buf = new Uint8Array(await res.arrayBuffer());
      assert(buf.byteLength >= check.minBytes, `${check.path} payload too small: ${buf.byteLength}`);
    }

    const sitemapRes = await fetch(`${BASE_URL}/sitemap.xml`);
    assert(sitemapRes.status === 200, `/sitemap.xml returned ${sitemapRes.status}`);
    const sitemapXml = await sitemapRes.text();
    assert(sitemapXml.includes("/track-order"), "Sitemap missing /track-order");
    assert(/\/products\/\d+/.test(sitemapXml), "Sitemap missing product detail URLs");
  });

  // 2. Catalog & Quick Search API
  let targetProductId = null;
  let targetSize = null;
  let targetVariantId = null;
  await step("Catalog search & product detail variants", async () => {
    const client = new CookieClient(BASE_URL);
    const listRes = await client.fetchJson("/api/v1/products?pageSize=6");
    assert(listRes.ok, `Catalog API failed (${listRes.status})`);
    const items = listRes.data?.data?.products?.items || [];
    assert(items.length > 0, "Expected at least 1 product in catalog");

    const suggestRes = await client.fetchJson(
      `/api/v1/products/suggest?q=${encodeURIComponent("Polo")}`
    );
    assert(suggestRes.ok, `Suggest v1 API failed (${suggestRes.status})`);
    assert(
      Array.isArray(suggestRes.data?.data),
      "Expected suggest v1 response data array"
    );

    const searchRes = await client.fetchJson(
      `/api/v1/products?q=${encodeURIComponent("Blazer")}&pageSize=6`
    );
    assert(searchRes.ok, `Search API failed (${searchRes.status})`);
    const searchItems = searchRes.data?.data?.products?.items || [];
    assert(searchItems.length > 0, "Expected at least 1 product for query 'Blazer'");

    for (const item of items) {
      const pid = item.productId;
      const detailRes = await client.fetchJson(`/api/v1/products/${pid}`);
      assert(detailRes.ok, `Product detail ${pid} failed`);
      const detail = detailRes.data?.data;
      const inStockVariant = (detail?.variants || []).find(
        (v) => (v.stock ?? 0) > 1
      );
      if (inStockVariant) {
        targetProductId = detail.productId;
        targetSize = inStockVariant.size;
        targetVariantId = inStockVariant.variantId;
        break;
      }
    }
    assert(targetProductId !== null, "No in-stock variant found for smoke test");

    const quickViewRes = await client.fetchJson(
      `/api/v1/products/${targetProductId}/quick-view`
    );
    assert(quickViewRes.ok, `Quick-view v1 API failed (${quickViewRes.status})`);
    assert(
      quickViewRes.data?.data?.productId === targetProductId,
      "Expected matching productId from v1 quick-view"
    );

    const voucherCheckRes = await client.fetchJson(
      "/api/v1/vouchers/validate?code=INVALID999&subtotal=400000"
    );
    assert(
      voucherCheckRes.ok && voucherCheckRes.data?.data?.valid === false,
      "Expected v1 voucher validation response"
    );

    const ssrDetailRes = await fetch(`${BASE_URL}/products/${targetProductId}`);
    assert(
      ssrDetailRes.status === 200,
      `SSR /products/${targetProductId} returned ${ssrDetailRes.status}`
    );
    const ssrDetailHtml = await ssrDetailRes.text();
    assert(
      !ssrDetailHtml.includes("__next_error__"),
      `SSR /products/${targetProductId} rendered Next.js error boundary`
    );
  });

  // 2b. Stock Alert subscribe + idempotent duplicate guard
  const stockAlertEmail = `smoke.alert.${Date.now().toString().slice(-5)}@simmen.test`;
  await step("Stock alert subscription & idempotent deduplication", async () => {
    const client = new CookieClient(BASE_URL);
    const body = JSON.stringify({
      email: stockAlertEmail,
      variantId: targetVariantId,
      size: targetSize,
    });
    const first = await client.fetchJson(
      `/api/v1/products/${targetProductId}/stock-alerts`,
      {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body,
      }
    );
    assert(
      first.status === 201 && first.data?.data?.alreadySubscribed === false,
      `Expected 201 + alreadySubscribed=false, got ${first.status}`
    );

    const second = await client.fetchJson(
      `/api/v1/products/${targetProductId}/stock-alerts`,
      {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body,
      }
    );
    assert(
      second.status === 200 && second.data?.data?.alreadySubscribed === true,
      `Expected 200 + alreadySubscribed=true, got ${second.status}`
    );
  });

  // 3. Guest Cart -> Register & Login Cart Merge -> COD Checkout -> Track -> Cancel
  let smokeMemberClient = null;
  await step(
    "Guest cart -> User login merge -> COD order -> Track -> Cancel",
    async () => {
      const guest = new CookieClient(BASE_URL);

      const addPayload = {
        productId: targetProductId,
        size: targetSize,
        quantity: 1,
        ...(targetVariantId ? { variantId: targetVariantId } : {}),
      };

      const addRes = await guest.fetchJson("/api/v1/cart/add", {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify(addPayload),
      });
      assert(addRes.ok, `Guest /api/v1/cart/add failed (${addRes.status})`);
      assert(
        (addRes.data?.data?.totalItems ?? 0) >= 1,
        "Expected guest cart totalItems >= 1"
      );

      const clearRes = await guest.fetchJson("/api/v1/cart/clear", {
        method: "POST",
      });
      assert(clearRes.ok, `Guest /api/v1/cart/clear failed (${clearRes.status})`);
      assert(
        clearRes.data?.data?.status === "CLEARED",
        `Expected cart/clear status CLEARED, got ${clearRes.data?.data?.status}`
      );
      assert(
        clearRes.data?.data?.totalItems === 0 &&
          Array.isArray(clearRes.data?.data?.items) &&
          clearRes.data.data.items.length === 0,
        "Expected empty cart payload after /api/v1/cart/clear"
      );

      const reAddRes = await guest.fetchJson("/api/v1/cart/add", {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify(addPayload),
      });
      assert(reAddRes.ok, `Guest re-add /api/v1/cart/add failed (${reAddRes.status})`);
      assert(
        (reAddRes.data?.data?.totalItems ?? 0) >= 1,
        "Expected guest cart totalItems >= 1 after re-add"
      );

      const suffix = Date.now().toString().slice(-6);
      const username = `smoketest_${suffix}`;
      const password = "SmokeTestPassword123!";
      const phone = `0987${suffix}`;
      const regRes = await guest.fetchJson("/api/v1/auth/register", {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({
          fullName: "Khach Smoke Test",
          username,
          email: `${username}@simmen.test`,
          phone,
          address: "248 Ly Chinh Thang, Quan 3, TP.HCM",
          password,
          confirmPassword: password,
        }),
      });
      assert(
        regRes.status === 200 || regRes.status === 201,
        `Register failed (${regRes.status}): ${JSON.stringify(regRes.data)}`
      );

      const loginRes = await guest.fetchJson("/api/v1/auth/login", {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({ username, password }),
      });
      assert(
        loginRes.ok,
        `Login after register failed (${loginRes.status}): ${JSON.stringify(loginRes.data)}`
      );
      guest.csrf = null; // session rotated on login

      const mergedCart = await guest.fetchJson("/api/v1/cart");
      assert(mergedCart.ok, `GET /api/v1/cart failed (${mergedCart.status})`);
      assert(
        (mergedCart.data?.data?.totalItems ?? 0) >= 1,
        "Guest cart item did not merge into logged-in user session"
      );

      const orderRes = await guest.fetchJson("/api/v1/orders", {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({
          receiverName: "Khach Smoke Test",
          receiverPhone: phone,
          shippingAddress: "248 Ly Chinh Thang, Quan 3, TP.HCM",
          note: "Automated E2E Smoke Order",
          paymentMethod: "COD",
        }),
      });
      assert(
        orderRes.status === 201 || orderRes.status === 200,
        `Place COD order failed (${orderRes.status}): ${JSON.stringify(orderRes.data)}`
      );
      const orderId = orderRes.data?.data?.orderId;
      assert(orderId, "Missing orderId from created order");

      const trackRes = await guest.fetchJson(
        `/api/v1/orders/track?orderId=${orderId}&contact=${encodeURIComponent(phone)}`
      );
      assert(
        trackRes.ok && trackRes.data?.data?.orderId === orderId,
        `Track order failed (${trackRes.status})`
      );

      const cancelRes = await guest.fetchJson(
        `/api/v1/orders/${orderId}/cancel`,
        { method: "POST" }
      );
      assert(
        cancelRes.ok,
        `Cancel order #${orderId} failed (${cancelRes.status}): ${JSON.stringify(cancelRes.data)}`
      );

      const memberAlertRes = await guest.fetchJson(
        `/api/v1/products/${targetProductId}/stock-alerts`,
        {
          method: "POST",
          headers: { "Content-Type": "application/json" },
          body: JSON.stringify({
            email: `${username}@simmen.test`,
            variantId: targetVariantId,
            size: targetSize,
          }),
        }
      );
      assert(
        memberAlertRes.status === 201 || memberAlertRes.status === 200,
        `Member stock alert subscribe failed (${memberAlertRes.status})`
      );
      smokeMemberClient = guest;
    }
  );

  // 4. Security Guard: Anonymous cache revalidation must return 401
  await step("Anonymous /api/internal/revalidate returns 401", async () => {
    const res = await fetch(`${BASE_URL}/api/internal/revalidate`, {
      method: "POST",
      headers: {
        "Content-Type": "application/json",
        "X-Requested-With": "SIMMEN-Admin",
      },
      body: JSON.stringify({}),
    });
    assert(
      res.status === 401,
      `Expected 401 for anonymous revalidation, got ${res.status}`
    );
  });

  // 5. Admin Auth + Category CRUD + On-Demand Cache Revalidate
  await step("Admin auth + Category CRUD + /api/internal/revalidate", async () => {
    const admin = new CookieClient(BASE_URL);
    const loginRes = await admin.fetchJson("/api/v1/auth/login", {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify({ username: "admin", password: "123" }),
    });
    assert(loginRes.ok, `Admin login failed (${loginRes.status})`);
    admin.csrf = null;

    const dashRes = await admin.fetchJson("/api/v1/admin/dashboard");
    assert(dashRes.ok, `Admin dashboard API failed (${dashRes.status})`);
    assert(
      (dashRes.data?.data?.pendingStockAlertCount ?? 0) >= 1,
      `Expected pendingStockAlertCount >= 1, got ${dashRes.data?.data?.pendingStockAlertCount}`
    );

    const catName = `SmokeCat_${Date.now().toString().slice(-5)}`;
    const createRes = await admin.fetchJson("/api/v1/admin/categories", {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify({
        categoryName: catName,
        description: "Temporary category created by e2e-smoke.mjs",
      }),
    });
    assert(
      createRes.ok && createRes.data?.data?.categoryId,
      `Admin create category failed (${createRes.status})`
    );
    const categoryId = createRes.data.data.categoryId;

    const revalidateRes = await admin.fetchJson("/api/internal/revalidate", {
      method: "POST",
      headers: {
        "Content-Type": "application/json",
        "X-Requested-With": "SIMMEN-Admin",
      },
      body: JSON.stringify({ productId: targetProductId }),
    });
    assert(
      revalidateRes.ok && revalidateRes.data?.revalidated === true,
      `Admin revalidate failed (${revalidateRes.status})`
    );

    const deleteRes = await admin.fetchJson(
      `/api/v1/admin/categories/${categoryId}`,
      { method: "DELETE" }
    );
    assert(deleteRes.ok, `Admin delete category failed (${deleteRes.status})`);

    const alertsRes = await admin.fetchJson(
      "/api/v1/admin/stock-alerts?status=PENDING&page=1&pageSize=20"
    );
    assert(alertsRes.ok, `Admin stock alerts GET failed (${alertsRes.status})`);
    const pendingItems = alertsRes.data?.data?.items || [];
    assert(
      pendingItems.some((item) => item.email === stockAlertEmail),
      "Expected smoke stock alert in Admin PENDING list"
    );

    const notifyRes = await admin.fetchJson(
      `/api/v1/admin/stock-alerts/products/${targetProductId}/notify`,
      { method: "POST" }
    );
    assert(
      notifyRes.ok && (notifyRes.data?.data?.notifiedCount ?? 0) >= 1,
      `Expected notifiedCount >= 1, got ${JSON.stringify(notifyRes.data)}`
    );

    const notifyRepeatRes = await admin.fetchJson(
      `/api/v1/admin/stock-alerts/products/${targetProductId}/notify`,
      { method: "POST" }
    );
    assert(
      notifyRepeatRes.ok && notifyRepeatRes.data?.data?.notifiedCount === 0,
      `Expected notifiedCount === 0 on repeat, got ${JSON.stringify(notifyRepeatRes.data)}`
    );

    const csvRes = await admin.rawFetch(
      "/api/v1/admin/orders/export.csv?q=SIMMEN_NO_MATCH_999999",
      { method: "GET" }
    );
    assert(csvRes.status === 200, `Admin orders CSV export returned ${csvRes.status}`);
    const csvContentType = csvRes.headers.get("content-type") || "";
    assert(
      csvContentType.includes("text/csv"),
      `Expected text/csv Content-Type, got ${csvContentType}`
    );
    const csvText = await csvRes.text();
    assert(
      csvText.includes("OrderId,OrderDate,ReceiverName"),
      "CSV export missing header columns"
    );
    const csvLines = csvText.trim().split(/\r?\n/).filter(Boolean);
    assert(
      csvLines.length === 1,
      `Expected 1 header-only line for non-matching ?q CSV filter, got ${csvLines.length}`
    );

    if (smokeMemberClient) {
      const notifRes = await smokeMemberClient.fetchJson("/api/v1/account/notifications");
      assert(
        notifRes.ok,
        `Member notifications fetch failed (${notifRes.status})`
      );
      const notifItems = notifRes.data?.data?.page?.items || [];
      assert(
        notifItems.some(
          (n) =>
            n.linkUrl === `/products/${targetProductId}` && n.type === "PROMO"
        ),
        `Expected in-app PROMO restock notification linking to /products/${targetProductId}`
      );
    }
  });

  console.log("ALL E2E SMOKE CHECKS PASSED!");
}

main().catch((err) => {
  console.error("E2E SMOKE FAILED:", err);
  process.exit(1);
});
