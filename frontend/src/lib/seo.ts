import { resolveAssetUrl } from "@/lib/format";
import type { ProductDetailResponse } from "@/types/api";

export const SITE_URL = (
  process.env.NEXT_PUBLIC_SITE_URL || "http://localhost:3000"
).replace(/\/+$/, "");

export function toAbsoluteUrl(path: string): string {
  if (!path) return SITE_URL;
  if (/^https?:\/\//i.test(path)) return path;
  const normalized = path.startsWith("/") ? path : `/${path}`;
  return `${SITE_URL}${normalized}`;
}

export function safeJsonLd(data: unknown): string {
  return JSON.stringify(data).replace(/</g, "\\u003c");
}

export function buildOrganizationJsonLd() {
  const socialLinks = [
    process.env.NEXT_PUBLIC_SOCIAL_FACEBOOK?.trim(),
    process.env.NEXT_PUBLIC_SOCIAL_INSTAGRAM?.trim(),
  ].filter((url): url is string => Boolean(url && /^https?:\/\//i.test(url)));

  const org: Record<string, unknown> = {
    "@context": "https://schema.org",
    "@type": "Organization",
    name: "SIMMEN Menswear",
    url: SITE_URL,
    logo: toAbsoluteUrl("/images_simmen/banner_1.jpg"),
    description:
      "Thương hiệu thời trang nam thiết kế tối giản chuẩn phom dáng nam giới Việt — Polo, Sơ mi Oxford, Quần Tây Sidetab và Blazer.",
  };

  if (socialLinks.length > 0) {
    org.sameAs = socialLinks;
  }

  return org;
}

export function buildWebsiteJsonLd() {
  return {
    "@context": "https://schema.org",
    "@type": "WebSite",
    name: "SIMMEN Menswear",
    url: SITE_URL,
    potentialAction: {
      "@type": "SearchAction",
      target: `${SITE_URL}/products?q={search_term_string}`,
      "query-input": "required name=search_term_string",
    },
  };
}

export interface BreadcrumbItem {
  name: string;
  path: string;
}

export function buildBreadcrumbJsonLd(items: BreadcrumbItem[]) {
  return {
    "@context": "https://schema.org",
    "@type": "BreadcrumbList",
    itemListElement: items.map((item, idx) => ({
      "@type": "ListItem",
      position: idx + 1,
      name: item.name,
      item: toAbsoluteUrl(item.path),
    })),
  };
}

export function buildProductJsonLd(product: ProductDetailResponse) {
  const images =
    product.galleryImages.length > 0
      ? product.galleryImages.map((img) =>
          toAbsoluteUrl(resolveAssetUrl(img.imageUrl))
        )
      : [toAbsoluteUrl(resolveAssetUrl(product.image))];

  const sku = product.variants[0]?.sku || `SM-${product.productId}`;

  const schema: Record<string, unknown> = {
    "@context": "https://schema.org",
    "@type": "Product",
    name: product.productName,
    image: images,
    description:
      product.description ||
      `${product.productName} — Thiết kế thời trang nam cao cấp SIMMEN.`,
    sku,
    brand: {
      "@type": "Brand",
      name: "SIMMEN",
    },
    category: product.categoryName,
    offers: {
      "@type": "Offer",
      url: toAbsoluteUrl(`/products/${product.productId}`),
      priceCurrency: "VND",
      price: product.price,
      availability: product.inStock
        ? "https://schema.org/InStock"
        : "https://schema.org/OutOfStock",
    },
  };

  if (product.ratingStats.totalReviews > 0) {
    schema.aggregateRating = {
      "@type": "AggregateRating",
      ratingValue: Number(product.ratingStats.averageRating.toFixed(1)),
      reviewCount: product.ratingStats.totalReviews,
    };
  }

  return schema;
}
