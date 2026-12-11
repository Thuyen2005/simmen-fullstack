import { NextResponse, type NextRequest } from "next/server";
import { revalidateCatalogCache } from "@/lib/cached-catalog";
import { getBackendBaseUrl } from "@/lib/server-api";
import type { ApiResponse, AuthMeResponse } from "@/types/api";

export async function POST(request: NextRequest) {
  const fetchSite = request.headers.get("sec-fetch-site");
  const requestedWith = request.headers.get("x-requested-with");
  if (fetchSite === "cross-site" || requestedWith !== "SIMMEN-Admin") {
    return NextResponse.json(
      { success: false, message: "Yêu cầu không hợp lệ." },
      { status: 403, headers: { "Cache-Control": "no-store" } }
    );
  }

  const cookieHeader = request.headers.get("cookie") || "";
  if (!cookieHeader.trim()) {
    return NextResponse.json(
      { success: false, message: "Vui lòng đăng nhập." },
      { status: 401, headers: { "Cache-Control": "no-store" } }
    );
  }

  let mePayload: ApiResponse<AuthMeResponse> | null = null;
  try {
    const res = await fetch(`${getBackendBaseUrl()}/api/v1/auth/me`, {
      method: "GET",
      headers: {
        Accept: "application/json",
        Cookie: cookieHeader,
      },
      cache: "no-store",
      signal: AbortSignal.timeout(4000),
    });

    if (!res.ok) {
      return NextResponse.json(
        { success: false, message: "Phiên đăng nhập không hợp lệ." },
        { status: res.status === 403 ? 403 : 401, headers: { "Cache-Control": "no-store" } }
      );
    }
    mePayload = (await res.json()) as ApiResponse<AuthMeResponse>;
  } catch {
    return NextResponse.json(
      { success: false, message: "Không thể xác minh phiên Quản trị." },
      { status: 503, headers: { "Cache-Control": "no-store" } }
    );
  }

  if (!mePayload?.data?.authenticated || !mePayload.data.user) {
    return NextResponse.json(
      { success: false, message: "Vui lòng đăng nhập." },
      { status: 401, headers: { "Cache-Control": "no-store" } }
    );
  }

  if (mePayload.data.user.roleName !== "ADMIN") {
    return NextResponse.json(
      { success: false, message: "Chỉ Quản trị viên mới được phép làm mới bộ nhớ đệm." },
      { status: 403, headers: { "Cache-Control": "no-store" } }
    );
  }

  let productId: number | undefined;
  try {
    const body = (await request.json()) as { productId?: unknown };
    if (
      typeof body?.productId === "number" &&
      Number.isSafeInteger(body.productId) &&
      body.productId > 0
    ) {
      productId = body.productId;
    }
  } catch {
    // Body is optional
  }

  revalidateCatalogCache(productId);

  return NextResponse.json(
    {
      success: true,
      revalidated: true,
      productId: productId ?? null,
      timestamp: new Date().toISOString(),
    },
    { status: 200, headers: { "Cache-Control": "no-store" } }
  );
}
