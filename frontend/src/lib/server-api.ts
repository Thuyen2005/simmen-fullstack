import type { ApiResponse } from "@/types/api";

function getBackendBaseUrl(): string {
  return (
    process.env.BACKEND_INTERNAL_URL || "http://localhost:8080"
  ).replace(/\/+$/, "");
}

export interface ServerFetchResult<T> {
  data: T | null;
  error: string | null;
}

export async function serverApiGet<T>(
  path: string
): Promise<ServerFetchResult<T>> {
  const normalizedPath = path.startsWith("/") ? path : `/${path}`;
  try {
    const res = await fetch(`${getBackendBaseUrl()}${normalizedPath}`, {
      method: "GET",
      headers: { Accept: "application/json" },
      cache: "no-store",
    });

    if (!res.ok) {
      return {
        data: null,
        error: `Máy chủ trả về mã lỗi ${res.status}.`,
      };
    }

    const payload = (await res.json()) as ApiResponse<T>;
    if (!payload?.success || payload.data === undefined) {
      return {
        data: null,
        error: payload?.message || "Dữ liệu phản hồi không hợp lệ.",
      };
    }

    return { data: payload.data, error: null };
  } catch {
    return {
      data: null,
      error: "Không thể kết nối máy chủ dữ liệu SIMMEN.",
    };
  }
}
