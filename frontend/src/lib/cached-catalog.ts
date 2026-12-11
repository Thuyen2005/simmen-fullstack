import { cacheLife, cacheTag, revalidatePath, revalidateTag } from "next/cache";
import { fetchBackendJson, type ServerFetchResult } from "@/lib/server-api";
import type {
  CategoryDto,
  HomeCatalogResponse,
  ProductCatalogResponse,
  ProductDetailResponse,
  PublicVoucherDto,
} from "@/types/api";

export const CATALOG_TAGS = {
  all: "catalog",
  home: "catalog-home",
  categories: "catalog-categories",
  products: "catalog-products",
  vouchers: "catalog-vouchers",
} as const;

export function productCacheTag(productId: number): string {
  return `catalog-product-${productId}`;
}

function applyCatalogCachePolicy(
  hasData: boolean,
  ...tags: string[]
): void {
  if (hasData) {
    cacheLife("minutes");
    cacheTag(CATALOG_TAGS.all, ...tags);
    return;
  }
  // Avoid caching transient/offline backend errors for minutes during builds
  cacheLife({ stale: 0, revalidate: 1, expire: 5 });
}

export async function getCachedHomeCatalog(): Promise<
  ServerFetchResult<HomeCatalogResponse>
> {
  "use cache";
  const res = await fetchBackendJson<HomeCatalogResponse>("/api/v1/home");
  applyCatalogCachePolicy(Boolean(res.data), CATALOG_TAGS.home);
  return res;
}

export async function getCachedCategories(): Promise<
  ServerFetchResult<CategoryDto[]>
> {
  "use cache";
  const res = await fetchBackendJson<CategoryDto[]>("/api/v1/categories");
  applyCatalogCachePolicy(Boolean(res.data), CATALOG_TAGS.categories);
  return res;
}

export async function getCachedProductCatalog(
  apiPath: string
): Promise<ServerFetchResult<ProductCatalogResponse>> {
  "use cache";
  const res = await fetchBackendJson<ProductCatalogResponse>(apiPath);
  applyCatalogCachePolicy(Boolean(res.data), CATALOG_TAGS.products);
  return res;
}

export async function getCachedPublicVouchers(): Promise<
  ServerFetchResult<PublicVoucherDto[]>
> {
  "use cache";
  const res = await fetchBackendJson<PublicVoucherDto[]>("/api/v1/vouchers");
  applyCatalogCachePolicy(Boolean(res.data), CATALOG_TAGS.vouchers);
  return res;
}

export async function getCachedProductDetail(
  productId: number,
  reviewSize = 6
): Promise<ServerFetchResult<ProductDetailResponse>> {
  "use cache";
  const res = await fetchBackendJson<ProductDetailResponse>(
    `/api/v1/products/${productId}?reviewPage=1&reviewSize=${reviewSize}`
  );
  applyCatalogCachePolicy(
    Boolean(res.data),
    CATALOG_TAGS.products,
    productCacheTag(productId)
  );
  return res;
}

export function revalidateCatalogCache(productId?: number): void {
  revalidateTag(CATALOG_TAGS.all, { expire: 0 });
  revalidateTag(CATALOG_TAGS.home, { expire: 0 });
  revalidateTag(CATALOG_TAGS.categories, { expire: 0 });
  revalidateTag(CATALOG_TAGS.products, { expire: 0 });
  revalidateTag(CATALOG_TAGS.vouchers, { expire: 0 });

  revalidatePath("/");
  revalidatePath("/products");
  revalidatePath("/cart");
  revalidatePath("/vouchers");
  if (productId && Number.isSafeInteger(productId) && productId > 0) {
    revalidateTag(productCacheTag(productId), { expire: 0 });
    revalidatePath(`/products/${productId}`);
  }
}
