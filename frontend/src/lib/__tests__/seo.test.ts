import { describe, expect, it } from "vitest";
import {
  buildBreadcrumbJsonLd,
  buildOrganizationJsonLd,
  buildProductJsonLd,
  safeJsonLd,
  toAbsoluteUrl,
} from "@/lib/seo";
import type { ProductDetailResponse } from "@/types/api";

describe("seo.ts", () => {
  it("escapes < in JSON-LD output to prevent script injection", () => {
    const raw = safeJsonLd({ title: "Polo </script><script>alert(1)" });
    expect(raw).not.toContain("</script>");
    expect(raw).toContain("\\u003c/script>");
  });

  it("normalizes relative paths into absolute URLs", () => {
    expect(toAbsoluteUrl("products/1")).toMatch(/\/products\/1$/);
    expect(toAbsoluteUrl("https://cdn.example.com/a.jpg")).toBe(
      "https://cdn.example.com/a.jpg"
    );
  });

  it("builds valid Product & BreadcrumbList schema.org payloads", () => {
    const product: ProductDetailResponse = {
      productId: 1,
      productName: "Áo Polo Pique",
      price: 490000,
      stock: 5,
      sizes: ["M", "L"],
      image: "/images_simmen/sp01.jpg",
      description: "Cotton Pique cao cấp",
      categoryId: 1,
      categoryName: "Áo Polo Nam",
      inStock: true,
      createdAt: "2026-12-01T00:00:00",
      variants: [
        {
          variantId: 10,
          sku: "SM-001-M",
          size: "M",
          colorName: "Đen",
          colorHex: "#111111",
          stock: 5,
          effectivePrice: 490000,
        },
      ],
      galleryImages: [],
      ratingStats: {
        averageRating: 4.8,
        totalReviews: 12,
        starCounts: { "5": 10, "4": 2 },
      },
      reviews: {
        items: [],
        page: 1,
        size: 6,
        totalItems: 0,
        totalPages: 0,
        hasNext: false,
        hasPrevious: false,
      },
      relatedProducts: [],
    };

    const jsonLd = buildProductJsonLd(product);
    expect(jsonLd["@type"]).toBe("Product");
    expect(jsonLd.sku).toBe("SM-001-M");
    expect(
      (jsonLd.aggregateRating as { reviewCount: number }).reviewCount
    ).toBe(12);

    const crumbs = buildBreadcrumbJsonLd([
      { name: "Trang chủ", path: "/" },
      { name: "Áo Polo Pique", path: "/products/1" },
    ]);
    expect(crumbs.itemListElement).toHaveLength(2);
    expect(crumbs.itemListElement[1].position).toBe(2);
  });

  it("omits placeholder sameAs links in Organization JSON-LD unless configured", () => {
    const org = buildOrganizationJsonLd();
    expect(org["@type"]).toBe("Organization");
    expect(org.name).toBe("SIMMEN Menswear");
    expect(org.sameAs).toBeUndefined();
  });
});
