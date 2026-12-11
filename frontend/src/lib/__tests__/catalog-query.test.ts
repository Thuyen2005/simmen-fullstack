import { describe, expect, it } from "vitest";
import {
  buildCatalogApiPath,
  buildCatalogUrl,
  countActiveFilters,
  parseCatalogSearchParams,
} from "@/lib/catalog-query";

describe("catalog-query.ts", () => {
  it("parses category aliases, sanitized query, prices, size, sort, and page", () => {
    const state = parseCatalogSearchParams({
      cid: "2",
      q: "  Oxford Shirt ",
      minPrice: "300000",
      maxPrice: "800000",
      size: "xl",
      sort: "price_asc",
      page: "3",
    });

    expect(state).toEqual({
      categoryId: 2,
      q: "Oxford Shirt",
      minPrice: 300000,
      maxPrice: 800000,
      size: "XL",
      sort: "price_asc",
      page: 3,
    });
  });

  it("drops inverted maxPrice and defaults invalid page/sort", () => {
    const state = parseCatalogSearchParams({
      minPrice: "900000",
      maxPrice: "400000",
      sort: "unknown",
      page: "-5",
    });

    expect(state.maxPrice).toBeUndefined();
    expect(state.sort).toBe("newest");
    expect(state.page).toBe(1);
  });

  it("builds frontend catalog URLs and resets page on filter change", () => {
    const current = {
      categoryId: 1,
      q: "Polo",
      sort: "price_desc" as const,
      page: 4,
    };

    expect(buildCatalogUrl({ size: "L" }, current)).toBe(
      "/products?categoryId=1&q=Polo&size=L&sort=price_desc"
    );
    expect(buildCatalogUrl({ page: 5 }, current, false)).toBe(
      "/products?categoryId=1&q=Polo&sort=price_desc&page=5"
    );
    expect(buildCatalogUrl({})).toBe("/products");
  });

  it("builds backend /api/v1/products path and counts active filters", () => {
    const state = {
      categoryId: 3,
      q: "Blazer",
      minPrice: 500000,
      size: "XL",
      sort: "price_asc" as const,
      page: 2,
    };

    expect(buildCatalogApiPath(state, 12)).toBe(
      "/api/v1/products?categoryId=3&q=Blazer&minPrice=500000&size=XL&sort=price_asc&page=2&pageSize=12"
    );
    expect(countActiveFilters(state)).toBe(5);
  });
});
