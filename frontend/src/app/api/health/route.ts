import { NextResponse } from "next/server";
import { getBackendBaseUrl } from "@/lib/server-api";

export async function GET() {
  const backendUrl = `${getBackendBaseUrl()}/actuator/health`;
  let backendUp = false;

  try {
    const res = await fetch(backendUrl, {
      method: "GET",
      headers: { Accept: "application/json" },
      cache: "no-store",
      signal: AbortSignal.timeout(3000),
    });
    backendUp = res.ok;
  } catch {
    backendUp = false;
  }

  return NextResponse.json(
    {
      status: "UP",
      service: "simmen-frontend",
      backend: backendUp ? "UP" : "DEGRADED",
      timestamp: new Date().toISOString(),
    },
    {
      status: 200,
      headers: {
        "Cache-Control": "no-store",
      },
    }
  );
}
