export type CatalogSortOption = "newest" | "price_asc" | "price_desc";

export interface CatalogFilterState {
  categoryId?: number;
  q?: string;
  minPrice?: number;
  maxPrice?: number;
  size?: string;
  sort: CatalogSortOption;
  page: number;
}

export interface PricePreset {
  id: string;
  label: string;
  minPrice?: number;
  maxPrice?: number;
}

export const PRICE_PRESETS: PricePreset[] = [
  { id: "under-400", label: "Dưới 400.000₫", maxPrice: 400_000 },
  {
    id: "400-700",
    label: "400.000₫ – 700.000₫",
    minPrice: 400_000,
    maxPrice: 700_000,
  },
  {
    id: "700-1200",
    label: "700.000₫ – 1.200.000₫",
    minPrice: 700_000,
    maxPrice: 1_200_000,
  },
  { id: "over-1200", label: "Trên 1.200.000₫", minPrice: 1_200_000 },
];

export const SORT_OPTIONS: Array<{ value: CatalogSortOption; label: string }> = [
  { value: "newest", label: "Mới nhất" },
  { value: "price_asc", label: "Giá tăng dần" },
  { value: "price_desc", label: "Giá giảm dần" },
];

function pickSingle(
  value: string | string[] | undefined
): string | undefined {
  if (Array.isArray(value)) {
    return value[0];
  }
  return value;
}

function parsePositiveInt(raw: string | undefined): number | undefined {
  if (!raw) return undefined;
  const trimmed = raw.trim();
  if (!/^\d+$/.test(trimmed)) return undefined;
  const num = Number.parseInt(trimmed, 10);
  return Number.isSafeInteger(num) && num > 0 ? num : undefined;
}

function parseNonNegativeInt(raw: string | undefined): number | undefined {
  if (!raw) return undefined;
  const trimmed = raw.trim();
  if (!/^\d+$/.test(trimmed)) return undefined;
  const num = Number.parseInt(trimmed, 10);
  return Number.isSafeInteger(num) && num >= 0 ? num : undefined;
}

function parseSize(raw: string | undefined): string | undefined {
  if (!raw) return undefined;
  const clean = raw.trim().toUpperCase();
  return /^[A-Z0-9-]{1,10}$/.test(clean) ? clean : undefined;
}

function parseSort(raw: string | undefined): CatalogSortOption {
  if (raw === "price_asc" || raw === "price_desc") {
    return raw;
  }
  return "newest";
}

export function parseCatalogSearchParams(
  raw: Record<string, string | string[] | undefined>
): CatalogFilterState {
  const categoryId = parsePositiveInt(
    pickSingle(raw.categoryId) ||
      pickSingle(raw.cid) ||
      pickSingle(raw.category)
  );
  const rawQuery = pickSingle(raw.q) || pickSingle(raw.keyword);
  const cleanQuery = rawQuery ? rawQuery.trim().slice(0, 100) : undefined;
  const q = cleanQuery && cleanQuery.length > 0 ? cleanQuery : undefined;

  const minPrice = parseNonNegativeInt(pickSingle(raw.minPrice));
  let maxPrice = parseNonNegativeInt(pickSingle(raw.maxPrice));
  if (minPrice !== undefined && maxPrice !== undefined && maxPrice < minPrice) {
    maxPrice = undefined;
  }

  const size = parseSize(pickSingle(raw.size));
  const sort = parseSort(pickSingle(raw.sort));
  const page = parsePositiveInt(pickSingle(raw.page)) ?? 1;

  return {
    categoryId,
    q,
    minPrice,
    maxPrice,
    size,
    sort,
    page,
  };
}

export function buildCatalogUrl(
  patch: Partial<CatalogFilterState>,
  current?: CatalogFilterState,
  resetPage = true
): string {
  const merged: CatalogFilterState = {
    categoryId:
      "categoryId" in patch ? patch.categoryId : current?.categoryId,
    q: "q" in patch ? patch.q : current?.q,
    minPrice: "minPrice" in patch ? patch.minPrice : current?.minPrice,
    maxPrice: "maxPrice" in patch ? patch.maxPrice : current?.maxPrice,
    size: "size" in patch ? patch.size : current?.size,
    sort: patch.sort ?? current?.sort ?? "newest",
    page: resetPage ? 1 : (patch.page ?? current?.page ?? 1),
  };

  const params = new URLSearchParams();
  if (merged.categoryId !== undefined) {
    params.set("categoryId", String(merged.categoryId));
  }
  if (merged.q) {
    params.set("q", merged.q);
  }
  if (merged.minPrice !== undefined) {
    params.set("minPrice", String(merged.minPrice));
  }
  if (merged.maxPrice !== undefined) {
    params.set("maxPrice", String(merged.maxPrice));
  }
  if (merged.size) {
    params.set("size", merged.size);
  }
  if (merged.sort && merged.sort !== "newest") {
    params.set("sort", merged.sort);
  }
  if (merged.page > 1) {
    params.set("page", String(merged.page));
  }

  const qs = params.toString();
  return qs ? `/products?${qs}` : "/products";
}

export function buildCatalogApiPath(
  state: CatalogFilterState,
  pageSize = 12
): string {
  const params = new URLSearchParams();
  if (state.categoryId !== undefined) {
    params.set("categoryId", String(state.categoryId));
  }
  if (state.q) {
    params.set("q", state.q);
  }
  if (state.minPrice !== undefined) {
    params.set("minPrice", String(state.minPrice));
  }
  if (state.maxPrice !== undefined) {
    params.set("maxPrice", String(state.maxPrice));
  }
  if (state.size) {
    params.set("size", state.size);
  }
  params.set("sort", state.sort);
  params.set("page", String(state.page));
  params.set("pageSize", String(pageSize));
  return `/api/v1/products?${params.toString()}`;
}

export function countActiveFilters(state: CatalogFilterState): number {
  let count = 0;
  if (state.categoryId !== undefined) count++;
  if (state.q) count++;
  if (state.minPrice !== undefined || state.maxPrice !== undefined) count++;
  if (state.size) count++;
  if (state.sort !== "newest") count++;
  return count;
}
