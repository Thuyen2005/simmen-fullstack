export const CATALOG_TAGS = {
  all: "catalog",
  home: "catalog-home",
  categories: "catalog-categories",
  products: "catalog-products",
  vouchers: "catalog-vouchers",
} as const;

export function productCacheTag(productId: number): string {
  const safeId = Number.isSafeInteger(productId) && productId > 0 ? productId : 0;
  return `catalog-product-${safeId}`;
}

export function buildProductDetailCachePath(
  productId: number,
  reviewSize = 6
): string {
  const safeSize = Math.max(1, Math.min(30, Math.trunc(reviewSize) || 6));
  return `/api/v1/products/${productId}?reviewPage=1&reviewSize=${safeSize}`;
}
