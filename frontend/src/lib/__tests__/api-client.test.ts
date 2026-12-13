import { afterEach, beforeEach, describe, expect, it, vi } from "vitest";
import {
  ApiClientError,
  apiFetch,
  clearCsrfCache,
  onSessionInvalidated,
} from "@/lib/api-client";

describe("api-client.ts", () => {
  beforeEach(() => {
    clearCsrfCache();
  });

  afterEach(() => {
    vi.unstubAllGlobals();
    vi.restoreAllMocks();
  });

  it("performs GET without fetching CSRF token", async () => {
    const fetchMock = vi.fn().mockResolvedValue(
      new Response(JSON.stringify({ success: true, data: { ok: 1 } }), {
        status: 200,
      })
    );
    vi.stubGlobal("fetch", fetchMock);

    const res = await apiFetch<{ success: boolean; data: { ok: number } }>(
      "/api/v1/home"
    );
    expect(res.data.ok).toBe(1);
    expect(fetchMock).toHaveBeenCalledTimes(1);
  });

  it("fetches CSRF token before mutating requests and retries once on 403", async () => {
    const fetchMock = vi
      .fn()
      .mockResolvedValueOnce(
        new Response(
          JSON.stringify({
            success: true,
            data: {
              token: "csrf-1",
              headerName: "X-CSRF-TOKEN",
              parameterName: "_csrf",
            },
          }),
          { status: 200 }
        )
      )
      .mockResolvedValueOnce(
        new Response(
          JSON.stringify({ status: 403, detail: "CSRF expired" }),
          { status: 403 }
        )
      )
      .mockResolvedValueOnce(
        new Response(
          JSON.stringify({
            success: true,
            data: {
              token: "csrf-2",
              headerName: "X-CSRF-TOKEN",
              parameterName: "_csrf",
            },
          }),
          { status: 200 }
        )
      )
      .mockResolvedValueOnce(
        new Response(JSON.stringify({ success: true, data: { saved: true } }), {
          status: 200,
        })
      );

    vi.stubGlobal("fetch", fetchMock);

    const res = await apiFetch<{ success: boolean; data: { saved: boolean } }>(
      "/api/v1/cart/add",
      { method: "POST" }
    );
    expect(res.data.saved).toBe(true);
    expect(fetchMock).toHaveBeenCalledTimes(4);
  });

  it("parses RFC 7807 ProblemDetail into ApiClientError", async () => {
    const fetchMock = vi.fn().mockResolvedValue(
      new Response(
        JSON.stringify({
          status: 400,
          detail: "Dữ liệu không hợp lệ.",
          error: "VALIDATION_FAILED",
          fieldErrors: { code: "Mã không được trống" },
        }),
        { status: 400 }
      )
    );
    vi.stubGlobal("fetch", fetchMock);

    await expect(apiFetch("/api/v1/test")).rejects.toMatchObject({
      name: "ApiClientError",
      status: 400,
      code: "VALIDATION_FAILED",
      message: "Dữ liệu không hợp lệ.",
      fieldErrors: { code: "Mã không được trống" },
    } satisfies Partial<ApiClientError>);
  });

  it("clears CSRF cache and emits SESSION_EXPIRED on 401 session invalidation", async () => {
    const events: Array<{ code: string; message: string }> = [];
    const unsubscribe = onSessionInvalidated((ev) => events.push(ev));

    const fetchMock = vi
      .fn()
      .mockResolvedValueOnce(
        new Response(
          JSON.stringify({
            success: true,
            data: {
              token: "csrf-stale",
              headerName: "X-CSRF-TOKEN",
              parameterName: "_csrf",
            },
          }),
          { status: 200 }
        )
      )
      .mockResolvedValueOnce(
        new Response(
          JSON.stringify({
            status: 401,
            detail: "Phiên đăng nhập đã hết hạn.",
            error: "SESSION_EXPIRED",
          }),
          { status: 401 }
        )
      )
      .mockResolvedValueOnce(
        new Response(
          JSON.stringify({
            success: true,
            data: {
              token: "csrf-fresh",
              headerName: "X-CSRF-TOKEN",
              parameterName: "_csrf",
            },
          }),
          { status: 200 }
        )
      )
      .mockResolvedValueOnce(
        new Response(JSON.stringify({ success: true, data: { ok: true } }), {
          status: 200,
        })
      );

    vi.stubGlobal("fetch", fetchMock);

    await expect(
      apiFetch("/api/v1/cart/clear", { method: "POST" })
    ).rejects.toMatchObject({
      status: 401,
      code: "SESSION_EXPIRED",
    });

    expect(events).toEqual([
      { code: "SESSION_EXPIRED", message: "Phiên đăng nhập đã hết hạn." },
    ]);

    await apiFetch("/api/v1/cart/clear", { method: "POST" });
    expect(fetchMock).toHaveBeenCalledTimes(4);
    expect(fetchMock.mock.calls[2][0]).toBe("/api/v1/auth/csrf");

    unsubscribe();
  });

  it("emits ACCOUNT_LOCKED and stops notifying after unsubscribe", async () => {
    const listener = vi.fn();
    const unsubscribe = onSessionInvalidated(listener);

    const fetchMock = vi.fn().mockImplementation(() =>
      Promise.resolve(
        new Response(
          JSON.stringify({
            status: 401,
            detail: "Tài khoản đã bị khóa.",
            error: "ACCOUNT_LOCKED",
          }),
          { status: 401 }
        )
      )
    );
    vi.stubGlobal("fetch", fetchMock);

    await expect(apiFetch("/api/v1/auth/me")).rejects.toMatchObject({
      status: 401,
      code: "ACCOUNT_LOCKED",
    });
    expect(listener).toHaveBeenCalledTimes(1);
    expect(listener).toHaveBeenCalledWith({
      code: "ACCOUNT_LOCKED",
      message: "Tài khoản đã bị khóa.",
    });

    unsubscribe();

    await expect(apiFetch("/api/v1/auth/me")).rejects.toMatchObject({
      status: 401,
      code: "ACCOUNT_LOCKED",
    });
    expect(listener).toHaveBeenCalledTimes(1);
  });
});
