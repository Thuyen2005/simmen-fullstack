import { describe, expect, it } from "vitest";
import {
  clearRecentlyViewed,
  MAX_RECENTLY_VIEWED,
  readRecentlyViewed,
  recordRecentlyViewed,
  RECENTLY_VIEWED_STORAGE_KEY,
} from "../recently-viewed";
import type { ProductSummaryDto } from "@/types/api";

function makeStorage() {
  const store = new Map<string, string>();
  return {
    getItem: (key: string) => store.get(key) ?? null,
    setItem: (key: string, value: string) => {
      store.set(key, value);
    },
    removeItem: (key: string) => {
      store.delete(key);
    },
  };
}

function makeProduct(id: number): ProductSummaryDto {
  return {
    productId: id,
    productName: `San pham ${id}`,
    price: 590000,
    stock: 10,
    sizes: ["M", "L"],
    image: `/images_simmen/sp0${id}.jpg`,
    categoryId: 1,
    categoryName: "Áo Sơ Mi",
    inStock: true,
    createdAt: "2026-12-11T00:00:00",
  };
}

describe("recently-viewed store", () => {
  it("deduplicates viewed items newest-first and caps list length", () => {
    const storage = makeStorage();
    for (let i = 1; i <= MAX_RECENTLY_VIEWED + 3; i += 1) {
      recordRecentlyViewed(makeProduct(i), storage);
    }
    recordRecentlyViewed(makeProduct(5), storage);

    const list = readRecentlyViewed(undefined, storage);
    expect(list).toHaveLength(MAX_RECENTLY_VIEWED);
    expect(list[0].productId).toBe(5);

    const filtered = readRecentlyViewed(5, storage);
    expect(filtered.some((item) => item.productId === 5)).toBe(false);

    clearRecentlyViewed(storage);
    expect(readRecentlyViewed(undefined, storage)).toEqual([]);
  });

  it("recovers safely from corrupted storage payloads", () => {
    const storage = makeStorage();
    storage.setItem(RECENTLY_VIEWED_STORAGE_KEY, "{not-valid-json");
    expect(readRecentlyViewed(undefined, storage)).toEqual([]);
  });
});
