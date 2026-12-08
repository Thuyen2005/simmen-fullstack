"use client";

import { useState, type FormEvent } from "react";
import { RotateCcw, Search, SlidersHorizontal, X } from "lucide-react";
import { motion, useReducedMotion } from "motion/react";
import { Input } from "@/components/ui/input";
import {
  Sheet,
  SheetContent,
  SheetDescription,
  SheetHeader,
  SheetTitle,
} from "@/components/ui/sheet";
import { SM_SPRING } from "@/components/motion/motion-config";
import {
  buildCatalogUrl,
  countActiveFilters,
  PRICE_PRESETS,
  type CatalogFilterState,
} from "@/lib/catalog-query";
import { cn } from "@/lib/utils";
import type { CategoryDto } from "@/types/api";

interface FilterPanelProps {
  categories: CategoryDto[];
  availableSizes: string[];
  filters: CatalogFilterState;
  layoutIdPrefix: string;
  onNavigate: (url: string) => void;
}

function KeywordSearchForm({
  initialQuery,
  filters,
  onNavigate,
}: {
  initialQuery: string;
  filters: CatalogFilterState;
  onNavigate: (url: string) => void;
}) {
  const [keyword, setKeyword] = useState(initialQuery);

  const handleSubmit = (e: FormEvent<HTMLFormElement>) => {
    e.preventDefault();
    const trimmed = keyword.trim();
    onNavigate(
      buildCatalogUrl(
        { q: trimmed.length > 0 ? trimmed : undefined },
        filters
      )
    );
  };

  return (
    <form onSubmit={handleSubmit} className="space-y-2">
      <div className="relative">
        <Search className="pointer-events-none absolute top-1/2 left-3 size-3.5 -translate-y-1/2 text-[var(--sm-muted)]" />
        <Input
          value={keyword}
          onChange={(e) => setKeyword(e.target.value)}
          placeholder="Tên áo, quần, chất liệu..."
          aria-label="Tìm theo từ khóa trong danh mục"
          className="h-9 rounded-xl border-[var(--sm-border)] bg-background pr-8 pl-8 text-xs"
        />
        {keyword ? (
          <button
            type="button"
            aria-label="Xóa từ khóa"
            onClick={() => {
              setKeyword("");
              if (filters.q) {
                onNavigate(buildCatalogUrl({ q: undefined }, filters));
              }
            }}
            className="absolute top-1/2 right-2.5 -translate-y-1/2 text-[var(--sm-muted)] hover:text-foreground"
          >
            <X className="size-3.5" />
          </button>
        ) : null}
      </div>
      <button
        type="submit"
        className="w-full rounded-xl border border-[var(--sm-border)] bg-background px-3 py-1.5 text-xs font-medium text-foreground transition-colors hover:border-[var(--sm-gold)] hover:text-[var(--sm-gold)]"
      >
        Áp dụng từ khóa
      </button>
    </form>
  );
}

function PriceRangeForm({
  filters,
  onNavigate,
}: {
  filters: CatalogFilterState;
  onNavigate: (url: string) => void;
}) {
  const [minInput, setMinInput] = useState(
    filters.minPrice !== undefined ? String(filters.minPrice) : ""
  );
  const [maxInput, setMaxInput] = useState(
    filters.maxPrice !== undefined ? String(filters.maxPrice) : ""
  );
  const [priceError, setPriceError] = useState<string | null>(null);

  const handleApply = (e: FormEvent<HTMLFormElement>) => {
    e.preventDefault();
    const minVal = minInput.trim() ? Number.parseInt(minInput.trim(), 10) : undefined;
    const maxVal = maxInput.trim() ? Number.parseInt(maxInput.trim(), 10) : undefined;
    if (
      (minVal !== undefined && (!Number.isFinite(minVal) || minVal < 0)) ||
      (maxVal !== undefined && (!Number.isFinite(maxVal) || maxVal < 0))
    ) {
      setPriceError("Vui lòng nhập giá trị VND hợp lệ.");
      return;
    }
    if (minVal !== undefined && maxVal !== undefined && minVal > maxVal) {
      setPriceError("Giá tối thiểu không được lớn hơn giá tối đa.");
      return;
    }
    setPriceError(null);
    onNavigate(
      buildCatalogUrl({ minPrice: minVal, maxPrice: maxVal }, filters)
    );
  };

  return (
    <form onSubmit={handleApply} className="mt-3 space-y-2.5">
      <div className="grid grid-cols-2 gap-2">
        <Input
          type="number"
          min={0}
          step={50000}
          value={minInput}
          onChange={(e) => setMinInput(e.target.value)}
          placeholder="Từ (₫)"
          aria-label="Giá tối thiểu"
          className="sm-tabular h-8 rounded-lg border-[var(--sm-border)] bg-background text-xs"
        />
        <Input
          type="number"
          min={0}
          step={50000}
          value={maxInput}
          onChange={(e) => setMaxInput(e.target.value)}
          placeholder="Đến (₫)"
          aria-label="Giá tối đa"
          className="sm-tabular h-8 rounded-lg border-[var(--sm-border)] bg-background text-xs"
        />
      </div>
      {priceError ? (
        <p className="text-[11px] font-medium text-[var(--sm-crimson)]">
          {priceError}
        </p>
      ) : null}
      <button
        type="submit"
        className="w-full rounded-xl border border-[var(--sm-border)] bg-background px-3 py-1.5 text-xs font-medium text-foreground transition-colors hover:border-[var(--sm-gold)] hover:text-[var(--sm-gold)]"
      >
        Áp dụng khoảng giá
      </button>
    </form>
  );
}

function FilterPanelContent({
  categories,
  availableSizes,
  filters,
  layoutIdPrefix,
  onNavigate,
}: FilterPanelProps) {
  const prefersReduced = useReducedMotion();
  const activeCount = countActiveFilters(filters);
  const sizeOptions =
    availableSizes.length > 0 ? availableSizes : ["M", "L", "XL", "XXL"];

  return (
    <div className="space-y-6">
      {/* Keyword */}
      <section className="rounded-2xl border border-[var(--sm-border)] bg-[var(--sm-surface)] p-4">
        <h3 className="mb-3 text-xs font-semibold tracking-[0.16em] text-foreground uppercase">
          Tìm kiếm
        </h3>
        <KeywordSearchForm
          key={filters.q ?? ""}
          initialQuery={filters.q ?? ""}
          filters={filters}
          onNavigate={onNavigate}
        />
      </section>

      {/* Categories */}
      <section className="rounded-2xl border border-[var(--sm-border)] bg-[var(--sm-surface)] p-4">
        <h3 className="mb-3 text-xs font-semibold tracking-[0.16em] text-foreground uppercase">
          Danh mục
        </h3>
        <ul className="space-y-1">
          <li>
            <button
              type="button"
              onClick={() =>
                onNavigate(buildCatalogUrl({ categoryId: undefined }, filters))
              }
              className={cn(
                "flex w-full items-center justify-between rounded-xl px-3 py-2 text-left text-xs transition-colors",
                filters.categoryId === undefined
                  ? "bg-[var(--sm-gold-soft)] font-semibold text-foreground ring-1 ring-[var(--sm-gold)]/40"
                  : "text-[var(--sm-muted)] hover:bg-muted hover:text-foreground"
              )}
            >
              <span>Tất cả thiết kế</span>
            </button>
          </li>
          {categories.map((cat) => {
            const active = filters.categoryId === cat.categoryId;
            return (
              <li key={cat.categoryId}>
                <button
                  type="button"
                  onClick={() =>
                    onNavigate(
                      buildCatalogUrl(
                        { categoryId: active ? undefined : cat.categoryId },
                        filters
                      )
                    )
                  }
                  className={cn(
                    "flex w-full items-center justify-between rounded-xl px-3 py-2 text-left text-xs transition-colors",
                    active
                      ? "bg-[var(--sm-gold-soft)] font-semibold text-foreground ring-1 ring-[var(--sm-gold)]/40"
                      : "text-[var(--sm-muted)] hover:bg-muted hover:text-foreground"
                  )}
                >
                  <span className="truncate pr-2">{cat.categoryName}</span>
                  <span className="sm-tabular text-[11px] text-[var(--sm-muted)]">
                    {cat.productCount}
                  </span>
                </button>
              </li>
            );
          })}
        </ul>
      </section>

      {/* Price */}
      <section className="rounded-2xl border border-[var(--sm-border)] bg-[var(--sm-surface)] p-4">
        <h3 className="mb-3 text-xs font-semibold tracking-[0.16em] text-foreground uppercase">
          Khoảng giá
        </h3>
        <div className="space-y-1.5">
          {PRICE_PRESETS.map((preset) => {
            const active =
              filters.minPrice === preset.minPrice &&
              filters.maxPrice === preset.maxPrice;
            return (
              <button
                key={preset.id}
                type="button"
                onClick={() =>
                  onNavigate(
                    buildCatalogUrl(
                      active
                        ? { minPrice: undefined, maxPrice: undefined }
                        : {
                            minPrice: preset.minPrice,
                            maxPrice: preset.maxPrice,
                          },
                      filters
                    )
                  )
                }
                className={cn(
                  "flex w-full items-center justify-between rounded-xl border px-3 py-2 text-left text-xs transition-colors",
                  active
                    ? "border-[var(--sm-gold)] bg-[var(--sm-gold-soft)] font-semibold text-foreground"
                    : "border-[var(--sm-border)] bg-background/60 text-[var(--sm-muted)] hover:border-[var(--sm-gold)]/60 hover:text-foreground"
                )}
              >
                <span>{preset.label}</span>
              </button>
            );
          })}
        </div>

        <PriceRangeForm
          key={`${filters.minPrice ?? ""}-${filters.maxPrice ?? ""}`}
          filters={filters}
          onNavigate={onNavigate}
        />
      </section>

      {/* Size */}
      <section className="rounded-2xl border border-[var(--sm-border)] bg-[var(--sm-surface)] p-4">
        <h3 className="mb-3 text-xs font-semibold tracking-[0.16em] text-foreground uppercase">
          Kích cỡ
        </h3>
        <div className="flex flex-wrap gap-2">
          {sizeOptions.map((size) => {
            const active = filters.size?.toUpperCase() === size.toUpperCase();
            return (
              <button
                key={size}
                type="button"
                onClick={() =>
                  onNavigate(
                    buildCatalogUrl(
                      { size: active ? undefined : size },
                      filters
                    )
                  )
                }
                aria-pressed={active}
                className={cn(
                  "relative min-w-11 overflow-hidden rounded-xl border px-3 py-1.5 text-xs font-medium transition-colors",
                  active
                    ? "border-[var(--sm-gold)] text-[#faf9f6] dark:text-[#0b0d11]"
                    : "border-[var(--sm-border)] bg-background/60 text-foreground hover:border-[var(--sm-gold)]"
                )}
              >
                {active ? (
                  prefersReduced ? (
                    <span className="absolute inset-0 bg-[var(--sm-obsidian)] dark:bg-[var(--sm-gold)]" />
                  ) : (
                    <motion.span
                      layoutId={`catalog-size-${layoutIdPrefix}`}
                      transition={SM_SPRING}
                      className="absolute inset-0 bg-[var(--sm-obsidian)] dark:bg-[var(--sm-gold)]"
                    />
                  )
                ) : null}
                <span className="relative z-10">{size}</span>
              </button>
            );
          })}
        </div>
      </section>

      {activeCount > 0 ? (
        <button
          type="button"
          onClick={() => onNavigate("/products")}
          className="inline-flex w-full items-center justify-center gap-2 rounded-full border border-[var(--sm-border)] bg-transparent px-4 py-2 text-xs font-medium text-[var(--sm-muted)] transition-colors hover:border-[var(--sm-gold)] hover:text-foreground"
        >
          <RotateCcw className="size-3.5" />
          <span>Đặt lại toàn bộ bộ lọc</span>
        </button>
      ) : null}
    </div>
  );
}

export function CatalogDesktopSidebar({
  categories,
  availableSizes,
  filters,
  onNavigate,
}: {
  categories: CategoryDto[];
  availableSizes: string[];
  filters: CatalogFilterState;
  onNavigate: (url: string) => void;
}) {
  return (
    <aside
      aria-label="Bộ lọc sản phẩm"
      className="hidden w-64 shrink-0 self-start lg:sticky lg:top-24 lg:block"
    >
      <FilterPanelContent
        categories={categories}
        availableSizes={availableSizes}
        filters={filters}
        layoutIdPrefix="desktop"
        onNavigate={onNavigate}
      />
    </aside>
  );
}

export function CatalogMobileFilterTrigger({
  categories,
  availableSizes,
  filters,
  onNavigate,
}: {
  categories: CategoryDto[];
  availableSizes: string[];
  filters: CatalogFilterState;
  onNavigate: (url: string) => void;
}) {
  const [open, setOpen] = useState(false);
  const activeCount = countActiveFilters(filters);

  return (
    <>
      <button
        type="button"
        onClick={() => setOpen(true)}
        data-testid="mobile-filter-trigger"
        className="inline-flex h-9 items-center gap-2 rounded-full border border-[var(--sm-border)] bg-[var(--sm-surface)] px-4 text-xs font-medium text-foreground transition-colors hover:border-[var(--sm-gold)] lg:hidden"
      >
        <SlidersHorizontal className="size-3.5 text-[var(--sm-gold)]" />
        <span>Bộ lọc</span>
        {activeCount > 0 ? (
          <span className="sm-tabular flex min-w-5 items-center justify-center rounded-full bg-[var(--sm-obsidian)] px-1.5 py-0.5 text-[10px] font-semibold text-[#faf9f6] dark:bg-[var(--sm-gold)] dark:text-[#0b0d11]">
            {activeCount}
          </span>
        ) : null}
      </button>

      <Sheet open={open} onOpenChange={setOpen}>
        <SheetContent
          side="left"
          className="w-[88vw] max-w-sm overflow-y-auto p-0"
        >
          <SheetHeader className="border-b border-[var(--sm-border)] px-5 py-4">
            <SheetTitle className="font-heading text-lg">
              Lọc bộ sưu tập
            </SheetTitle>
            <SheetDescription className="text-xs">
              Chọn danh mục, kích cỡ và khoảng giá phù hợp.
            </SheetDescription>
          </SheetHeader>
          <div className="p-4">
            {open ? (
              <FilterPanelContent
                categories={categories}
                availableSizes={availableSizes}
                filters={filters}
                layoutIdPrefix="mobile"
                onNavigate={(url) => {
                  setOpen(false);
                  onNavigate(url);
                }}
              />
            ) : null}
          </div>
        </SheetContent>
      </Sheet>
    </>
  );
}
