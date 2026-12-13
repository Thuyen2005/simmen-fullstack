"use client";

import type { ApiResponse, CsrfTokenResponse, ProblemDetail } from "@/types/api";

export class ApiClientError extends Error {
  status: number;
  code: string;
  fieldErrors?: Record<string, string>;
  problem?: ProblemDetail;

  constructor(
    message: string,
    status: number,
    code = "API_ERROR",
    problem?: ProblemDetail
  ) {
    super(message);
    this.name = "ApiClientError";
    this.status = status;
    this.code = code;
    this.fieldErrors = problem?.fieldErrors;
    this.problem = problem;
  }
}

let cachedCsrf: CsrfTokenResponse | null = null;
let csrfInflight: Promise<CsrfTokenResponse> | null = null;

export type SessionInvalidatedCode = "SESSION_EXPIRED" | "ACCOUNT_LOCKED";

export interface SessionInvalidatedEvent {
  code: SessionInvalidatedCode;
  message: string;
}

type SessionInvalidatedListener = (event: SessionInvalidatedEvent) => void;

const sessionListeners = new Set<SessionInvalidatedListener>();

export function onSessionInvalidated(
  listener: SessionInvalidatedListener
): () => void {
  sessionListeners.add(listener);
  return () => {
    sessionListeners.delete(listener);
  };
}

function handleUnauthorizedError(err: ApiClientError): void {
  if (err.status !== 401) return;
  clearCsrfCache();
  if (err.code !== "SESSION_EXPIRED" && err.code !== "ACCOUNT_LOCKED") {
    return;
  }
  const payload: SessionInvalidatedEvent = {
    code: err.code,
    message: err.message,
  };
  for (const listener of sessionListeners) {
    try {
      listener(payload);
    } catch {
      // Isolate listener errors so other subscribers still receive session updates
    }
  }
}

export function clearCsrfCache(): void {
  cachedCsrf = null;
}

export async function getCsrfToken(
  forceRefresh = false
): Promise<CsrfTokenResponse> {
  if (!forceRefresh && cachedCsrf?.token) {
    return cachedCsrf;
  }
  if (!forceRefresh && csrfInflight) {
    return csrfInflight;
  }

  csrfInflight = fetch("/api/v1/auth/csrf", {
    method: "GET",
    credentials: "include",
    cache: "no-store",
  })
    .then(async (res) => {
      if (!res.ok) {
        throw new ApiClientError(
          "Không thể khởi tạo mã bảo mật phiên.",
          res.status,
          "CSRF_FETCH_FAILED"
        );
      }
      const json = (await res.json()) as ApiResponse<CsrfTokenResponse>;
      cachedCsrf = json.data;
      return json.data;
    })
    .finally(() => {
      csrfInflight = null;
    });

  return csrfInflight;
}

function isMutatingMethod(method?: string): boolean {
  const m = (method || "GET").toUpperCase();
  return m === "POST" || m === "PUT" || m === "PATCH" || m === "DELETE";
}

async function parseErrorResponse(res: Response): Promise<ApiClientError> {
  try {
    const raw = (await res.json()) as ProblemDetail;
    const msg =
      raw.detail ||
      raw.message ||
      raw.title ||
      `Yêu cầu thất bại (${res.status})`;
    const code = raw.error || `HTTP_${res.status}`;
    return new ApiClientError(msg, res.status, code, raw);
  } catch {
    return new ApiClientError(
      `Yêu cầu thất bại (${res.status})`,
      res.status,
      `HTTP_${res.status}`
    );
  }
}

export async function apiFetch<T>(
  url: string,
  init: RequestInit = {},
  retryOnCsrf = true
): Promise<T> {
  const headers = new Headers(init.headers);
  if (!headers.has("Accept")) {
    headers.set("Accept", "application/json");
  }

  const mutating = isMutatingMethod(init.method);
  if (mutating) {
    const csrf = await getCsrfToken(false);
    headers.set(csrf.headerName || "X-CSRF-TOKEN", csrf.token);
  }

  const res = await fetch(url, {
    ...init,
    headers,
    credentials: "include",
  });

  if (res.status === 403 && mutating && retryOnCsrf) {
    clearCsrfCache();
    const freshCsrf = await getCsrfToken(true);
    const retryHeaders = new Headers(init.headers);
    if (!retryHeaders.has("Accept")) {
      retryHeaders.set("Accept", "application/json");
    }
    retryHeaders.set(freshCsrf.headerName || "X-CSRF-TOKEN", freshCsrf.token);
    const retryRes = await fetch(url, {
      ...init,
      headers: retryHeaders,
      credentials: "include",
    });
    if (!retryRes.ok) {
      const err = await parseErrorResponse(retryRes);
      handleUnauthorizedError(err);
      throw err;
    }
    return (await retryRes.json()) as T;
  }

  if (!res.ok) {
    const err = await parseErrorResponse(res);
    handleUnauthorizedError(err);
    throw err;
  }

  return (await res.json()) as T;
}
