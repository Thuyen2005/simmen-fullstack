import type { ApiResponse } from "@/types/api";

export function getBackendBaseUrl(): string {
  return (
    process.env.BACKEND_INTERNAL_URL || "http://localhost:8080"
  ).replace(/\/+$/, "");
}

export interface ServerFetchResult<T> {
  data: T | null;
  error: string | null;
}

export async function fetchBackendJson<T>(
  path: string,
  init?: RequestInit
): Promise<ServerFetchResult<T>> {
  const normalizedPath = path.startsWith("/") ? path : `/${path}`;
  try {
    const res = await fetch(`${getBackendBaseUrl()}${normalizedPath}`, {
      method: "GET",
      ...init,
      headers: {
        Accept: "application/json",
        ...init?.headers,
      },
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

export async function serverApiGet<T>(
  path: string
): Promise<ServerFetchResult<T>> {
  return fetchBackendJson<T>(path, { cache: "no-store" });
}
