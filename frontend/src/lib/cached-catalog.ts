import { cacheLife, cacheTag, revalidatePath, revalidateTag } from "next/cache";
import { fetchBackendJson, type ServerFetchResult } from "@/lib/server-api";
import type {
  CategoryDto,
  HomeCatalogResponse,
  ProductCatalogResponse,
} from "@/types/api";

export const CATALOG_TAGS = {
  all: "catalog",
  home: "catalog-home",
  categories: "catalog-categories",
  products: "catalog-products",
} as const;

function applyCatalogCachePolicy(hasData: boolean, specificTag: string): void {
  if (hasData) {
    cacheLife("minutes");
    cacheTag(CATALOG_TAGS.all, specificTag);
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

export function revalidateCatalogCache(productId?: number): void {
  revalidateTag(CATALOG_TAGS.all, { expire: 0 });
  revalidateTag(CATALOG_TAGS.home, { expire: 0 });
  revalidateTag(CATALOG_TAGS.categories, { expire: 0 });
  revalidateTag(CATALOG_TAGS.products, { expire: 0 });

  revalidatePath("/");
  revalidatePath("/products");
  revalidatePath("/vouchers");
  if (productId && Number.isSafeInteger(productId) && productId > 0) {
    revalidatePath(`/products/${productId}`);
  }
}
