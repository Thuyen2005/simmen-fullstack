import type { ProductSummaryDto } from "@/types/api";

export const RECENTLY_VIEWED_STORAGE_KEY = "simmen:recently-viewed:v1";
export const MAX_RECENTLY_VIEWED = 8;

interface StorageLike {
  getItem(key: string): string | null;
  setItem(key: string, value: string): void;
  removeItem(key: string): void;
}

function getStorage(custom?: StorageLike | null): StorageLike | null {
  if (custom) return custom;
  if (typeof window === "undefined") return null;
  try {
    return window.localStorage;
  } catch {
    return null;
  }
}

export function readRecentlyViewed(
  excludeProductId?: number,
  customStorage?: StorageLike | null
): ProductSummaryDto[] {
  const storage = getStorage(customStorage);
  if (!storage) return [];
  try {
    const raw = storage.getItem(RECENTLY_VIEWED_STORAGE_KEY);
    if (!raw) return [];
    const parsed = JSON.parse(raw);
    if (!Array.isArray(parsed)) return [];
    const valid = parsed.filter(
      (item): item is ProductSummaryDto =>
        Boolean(item) &&
        typeof item.productId === "number" &&
        typeof item.productName === "string" &&
        typeof item.price === "number"
    );
    return excludeProductId
      ? valid.filter((item) => item.productId !== excludeProductId)
      : valid;
  } catch {
    return [];
  }
}

export function recordRecentlyViewed(
  product: ProductSummaryDto,
  customStorage?: StorageLike | null
): ProductSummaryDto[] {
  const storage = getStorage(customStorage);
  const current = readRecentlyViewed(undefined, customStorage);
  const next = [
    product,
    ...current.filter((item) => item.productId !== product.productId),
  ].slice(0, MAX_RECENTLY_VIEWED);

  if (storage) {
    try {
      storage.setItem(RECENTLY_VIEWED_STORAGE_KEY, JSON.stringify(next));
      if (typeof window !== "undefined") {
        window.dispatchEvent(new Event("simmen:recently-viewed"));
      }
    } catch {
      // Ignore storage quota or private-mode exceptions
    }
  }
  return next;
}

export function clearRecentlyViewed(customStorage?: StorageLike | null): void {
  const storage = getStorage(customStorage);
  if (!storage) return;
  try {
    storage.removeItem(RECENTLY_VIEWED_STORAGE_KEY);
  } catch {
    // Ignore storage errors
  }
}
