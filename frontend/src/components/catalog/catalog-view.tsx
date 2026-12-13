"use client";

import { useState, useTransition } from "react";
import dynamic from "next/dynamic";
import { useRouter } from "next/navigation";
import { ArrowUpDown, Loader2 } from "lucide-react";
import { ActiveFilterChips } from "@/components/catalog/active-filter-chips";
import {
  CatalogDesktopSidebar,
  CatalogMobileFilterTrigger,
} from "@/components/catalog/catalog-filters";
import { CatalogPagination } from "@/components/catalog/catalog-pagination";
import { StaggerGrid, StaggerItem } from "@/components/motion/stagger-grid";
import { ProductCard } from "@/components/product/product-card";
import { EmptyState } from "@/components/shared/empty-state";

const ProductQuickViewDialog = dynamic(
  () =>
    import("@/components/product/quick-view-dialog").then(
      (mod) => mod.ProductQuickViewDialog
    ),
  { ssr: false }
);
import {
  buildCatalogUrl,
  SORT_OPTIONS,
  type CatalogFilterState,
  type CatalogSortOption,
} from "@/lib/catalog-query";
import type { CategoryDto, ProductCatalogResponse } from "@/types/api";

interface CatalogViewProps {
  catalog: ProductCatalogResponse | null;
  categories: CategoryDto[];
  filters: CatalogFilterState;
  error: string | null;
}

export function CatalogView({
  catalog,
  categories,
  filters,
  error,
}: CatalogViewProps) {
  const router = useRouter();
  const [isPending, startTransition] = useTransition();
  const [quickViewId, setQuickViewId] = useState<number | null>(null);

  const navigate = (url: string) => {
    startTransition(() => {
      router.push(url);
    });
  };

  const paged = catalog?.products;
  const items = paged?.items ?? [];
  const availableSizes = catalog?.availableSizes ?? [];
  const totalItems = paged?.totalItems ?? 0;
  const gridKey = [
    filters.categoryId ?? "all",
    filters.q ?? "",
    filters.minPrice ?? "",
    filters.maxPrice ?? "",
    filters.size ?? "",
    filters.sort,
    filters.page,
  ].join("|");

  return (
    <div className="flex flex-col gap-8 lg:flex-row">
      <CatalogDesktopSidebar
        categories={categories}
        availableSizes={availableSizes}
        filters={filters}
        onNavigate={navigate}
      />

      <div className="min-w-0 flex-1">
        {/* Toolbar */}
        <div className="mb-5 flex flex-wrap items-center justify-between gap-3 border-b border-[var(--sm-border)] pb-4">
          <div className="flex items-center gap-3">
            <CatalogMobileFilterTrigger
              categories={categories}
              availableSizes={availableSizes}
              filters={filters}
              onNavigate={navigate}
            />
            <p className="text-xs text-[var(--sm-muted)] sm:text-sm">
              {error ? (
                "Không thể tải danh mục"
              ) : (
                <>
                  Hiển thị{" "}
                  <span className="sm-tabular font-semibold text-foreground">
                    {items.length}
                  </span>{" "}
                  /{" "}
                  <span className="sm-tabular font-semibold text-foreground">
                    {totalItems}
                  </span>{" "}
                  thiết kế
                </>
              )}
            </p>
            {isPending ? (
              <Loader2 className="size-4 animate-spin text-[var(--sm-gold)]" />
            ) : null}
          </div>

          <div className="flex items-center gap-2">
            <ArrowUpDown className="size-3.5 text-[var(--sm-muted)]" />
            <label htmlFor="catalog-sort" className="sr-only">
              Sắp xếp sản phẩm
            </label>
            <select
              id="catalog-sort"
              value={filters.sort}
              onChange={(e) =>
                navigate(
                  buildCatalogUrl(
                    { sort: e.target.value as CatalogSortOption },
                    filters
                  )
                )
              }
              className="rounded-full border border-[var(--sm-border)] bg-[var(--sm-surface)] px-3.5 py-2 text-xs leading-normal font-medium text-foreground outline-none transition-colors hover:border-[var(--sm-gold)] focus-visible:border-[var(--sm-gold)]"
            >
              {SORT_OPTIONS.map((opt) => (
                <option key={opt.value} value={opt.value}>
                  {opt.label}
                </option>
              ))}
            </select>
          </div>
        </div>

        <ActiveFilterChips
          filters={filters}
          categories={categories}
          onNavigate={navigate}
        />

        {error || !paged ? (
          <EmptyState
            title="Không thể tải bộ sưu tập"
            description={
              error ||
              "Hệ thống dữ liệu sản phẩm đang bảo trì ngắn hạn. Vui lòng thử tải lại."
            }
            actionLabel="Thử lại"
            onRetry={() => router.refresh()}
          />
        ) : items.length === 0 ? (
          <EmptyState
            title="Không tìm thấy thiết kế phù hợp"
            description="Thử nới rộng khoảng giá, đổi kích cỡ hoặc xóa bớt tiêu chí lọc để khám phá toàn bộ bộ sưu tập SIMMEN."
            actionLabel="Xóa toàn bộ bộ lọc"
            actionHref="/products"
          />
        ) : (
          <div className={isPending ? "opacity-75 transition-opacity" : ""}>
            <StaggerGrid
              key={gridKey}
              immediate
              className="grid grid-cols-2 gap-x-4 gap-y-8 sm:grid-cols-3 sm:gap-x-6"
            >
              {items.map((product) => (
                <StaggerItem key={product.productId}>
                  <ProductCard
                    product={product}
                    onQuickView={(pid) => setQuickViewId(pid)}
                  />
                </StaggerItem>
              ))}
            </StaggerGrid>

            <CatalogPagination
              page={paged.page}
              totalPages={paged.totalPages}
              filters={filters}
            />
          </div>
        )}
      </div>

      {quickViewId !== null ? (
        <ProductQuickViewDialog
          productId={quickViewId}
          open={true}
          onOpenChange={(open) => {
            if (!open) setQuickViewId(null);
          }}
        />
      ) : null}
    </div>
  );
}
