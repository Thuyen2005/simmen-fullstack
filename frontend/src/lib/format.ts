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
    trimmed.startsWith("data:")
  ) {
    return trimmed;
  }
  return trimmed.startsWith("/") ? trimmed : `/${trimmed}`;
}
