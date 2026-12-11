import { describe, expect, it } from "vitest";
import {
  buildProductDetailCachePath,
  CATALOG_TAGS,
  productCacheTag,
} from "../cache-tags";

describe("cache-tags helpers", () => {
  it("exposes stable catalog cache tags and product-specific tag", () => {
    expect(CATALOG_TAGS.all).toBe("catalog");
    expect(CATALOG_TAGS.vouchers).toBe("catalog-vouchers");
    expect(productCacheTag(12)).toBe("catalog-product-12");
    expect(productCacheTag(-3)).toBe("catalog-product-0");
  });

  it("clamps reviewSize in product detail cache path", () => {
    expect(buildProductDetailCachePath(5)).toBe(
      "/api/v1/products/5?reviewPage=1&reviewSize=6"
    );
    expect(buildProductDetailCachePath(5, 100)).toBe(
      "/api/v1/products/5?reviewPage=1&reviewSize=30"
    );
  });
});
