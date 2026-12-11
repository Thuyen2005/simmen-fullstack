import { NextResponse } from "next/server";
import { getBackendBaseUrl } from "@/lib/server-api";

const SAFE_REQUEST_ID_RE = /^[A-Za-z0-9._-]{1,64}$/;

function resolveRequestId(raw: string | null): string {
  const trimmed = raw?.trim();
  if (trimmed && SAFE_REQUEST_ID_RE.test(trimmed)) {
    return trimmed;
  }
  return crypto.randomUUID().replace(/-/g, "").slice(0, 16);
}

export async function GET(request: Request) {
  const requestId = resolveRequestId(request.headers.get("x-request-id"));
  const { searchParams } = new URL(request.url);
  const strict = searchParams.get("strict") === "true";

  const backendUrl = `${getBackendBaseUrl()}/actuator/health`;
  let backendUp = false;
  let backendLatencyMs = 0;

  const startedAt = Date.now();
  try {
    const res = await fetch(backendUrl, {
      method: "GET",
      headers: {
        Accept: "application/json",
        "X-Request-Id": requestId,
      },
      cache: "no-store",
      signal: AbortSignal.timeout(3000),
    });
    backendLatencyMs = Date.now() - startedAt;
    backendUp = res.ok;
  } catch {
    backendLatencyMs = Date.now() - startedAt;
    backendUp = false;
  }

  const httpStatus = strict && !backendUp ? 503 : 200;

  return NextResponse.json(
    {
      status: backendUp ? "UP" : "DEGRADED",
      service: "simmen-frontend",
      requestId,
      uptimeSeconds: Math.round(process.uptime()),
      checks: {
        frontend: { status: "UP" },
        backend: {
          status: backendUp ? "UP" : "DOWN",
          latencyMs: backendLatencyMs,
        },
      },
      backend: backendUp ? "UP" : "DEGRADED",
      timestamp: new Date().toISOString(),
    },
    {
      status: httpStatus,
      headers: {
        "Cache-Control": "no-store",
        "X-Request-Id": requestId,
      },
    }
  );
}
