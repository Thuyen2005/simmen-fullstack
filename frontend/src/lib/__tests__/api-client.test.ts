import { afterEach, beforeEach, describe, expect, it, vi } from "vitest";
import { ApiClientError, apiFetch, clearCsrfCache } from "@/lib/api-client";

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
});
