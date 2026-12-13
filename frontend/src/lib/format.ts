export const FREESHIP_THRESHOLD = 500_000;
export const DEFAULT_PRODUCT_IMAGE = "/images_simmen/default.jpg";

export function formatVnd(amount: number | null | undefined): string {
  const safe = typeof amount === "number" && Number.isFinite(amount) ? amount : 0;
  return `${new Intl.NumberFormat("vi-VN").format(safe)}₫`;
}

export function resolveAssetUrl(path: string | null | undefined): string {
  if (!path || !path.trim()) {
    return DEFAULT_PRODUCT_IMAGE;
  }
  const trimmed = path.trim();
  if (
    trimmed.startsWith("http://") ||
    trimmed.startsWith("https://") ||
    trimmed.startsWith("data:") ||
    trimmed.startsWith("blob:")
  ) {
    return trimmed;
  }
  return trimmed.startsWith("/") ? trimmed : `/${trimmed}`;
}

export function shouldBypassImageOptimization(
  src: string | null | undefined
): boolean {
  const url = resolveAssetUrl(src);
  const lower = url.toLowerCase();
  if (lower.startsWith("data:") || lower.startsWith("blob:")) {
    return true;
  }
  const pathWithoutQuery = lower.split(/[?#]/)[0] || "";
  if (pathWithoutQuery.endsWith(".svg")) {
    return true;
  }
  if (url.startsWith("/")) {
    return !(
      lower.startsWith("/images_simmen/") ||
      lower.startsWith("/uploads/") ||
      lower.startsWith("/assets/")
    );
  }
  try {
    const parsed = new URL(url);
    const host = parsed.hostname.toLowerCase();
    if (host === "img.vietqr.io") return false;
    if (host.endsWith(".pexels.com") || host === "pexels.com") return false;
    if (host.endsWith(".unsplash.com") || host === "unsplash.com") return false;
    if (host === "localhost" && (parsed.port === "8080" || parsed.port === "8081")) {
      return false;
    }
    return true;
  } catch {
    return true;
  }
}

export function resolveNotificationHref(
  linkUrl: string | null | undefined,
  type?: string
): string | null {
  if (!linkUrl) return null;
  const trimmed = linkUrl.trim();
  if (!trimmed.startsWith("/") || trimmed.startsWith("//")) {
    return null;
  }
  const orderMatch = /^\/orders\/(\d+)(?:[?#].*)?$/.exec(trimmed);
  if (orderMatch) {
    return `/account/orders/${orderMatch[1]}`;
  }
  if (trimmed === "/orders" || trimmed.startsWith("/orders?")) {
    return "/account/orders";
  }
  if (trimmed === "/profile") {
    return type?.toUpperCase() === "LOYALTY"
      ? "/account/loyalty"
      : "/account/profile";
  }
  if (trimmed === "/loyalty") {
    return "/account/loyalty";
  }
  return trimmed;
}
