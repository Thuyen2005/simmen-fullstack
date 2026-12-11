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
  await step("Health endpoint & Public SSR routes", async () => {
    const healthRes = await fetch(`${BASE_URL}/api/health`);
    assert(healthRes.status === 200, `/api/health returned ${healthRes.status}`);
    const health = await healthRes.json();
    assert(health.status === "UP", `Expected health status UP, got ${health.status}`);
    assert(health.backend === "UP", `Expected backend UP, got ${health.backend}`);

    const publicRoutes = [
      "/",
      "/products",
      "/vouchers",
      "/showrooms",
      "/about",
      "/policies",
      "/faq",
      "/track-order",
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
  });

  // 3. Guest Cart -> Register & Login Cart Merge -> COD Checkout -> Track -> Cancel
  await step(
    "Guest cart -> User login merge -> COD order -> Track -> Cancel",
    async () => {
      const guest = new CookieClient(BASE_URL);

      const addBody = new URLSearchParams({
        productId: String(targetProductId),
        size: targetSize,
        quantity: "1",
      });
      if (targetVariantId) {
        addBody.set("variantId", String(targetVariantId));
      }
      const addRes = await guest.fetchJson("/api/cart/add", {
        method: "POST",
        headers: { "Content-Type": "application/x-www-form-urlencoded" },
        body: addBody.toString(),
      });
      assert(addRes.ok, `Guest /api/cart/add failed (${addRes.status})`);
      assert(
        (addRes.data?.totalItems ?? 0) >= 1,
        "Expected guest cart totalItems >= 1"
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

      const mergedCart = await guest.fetchJson("/api/cart");
      assert(mergedCart.ok, `GET /api/cart failed (${mergedCart.status})`);
      assert(
        (mergedCart.data?.totalItems ?? 0) >= 1,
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
  });

  console.log("ALL E2E SMOKE CHECKS PASSED!");
}

main().catch((err) => {
  console.error("E2E SMOKE FAILED:", err);
  process.exit(1);
});
