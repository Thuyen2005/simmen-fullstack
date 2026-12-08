"use client";

import { AnimatePresence, motion, useReducedMotion } from "motion/react";
import { X } from "lucide-react";
import { SM_SPRING } from "@/components/motion/motion-config";
import {
  buildCatalogUrl,
  SORT_OPTIONS,
  type CatalogFilterState,
} from "@/lib/catalog-query";
import { formatVnd } from "@/lib/format";
import type { CategoryDto } from "@/types/api";

interface FilterChip {
  key: string;
  label: string;
  href: string;
}

export function ActiveFilterChips({
  filters,
  categories,
  onNavigate,
}: {
  filters: CatalogFilterState;
  categories: CategoryDto[];
  onNavigate: (url: string) => void;
}) {
  const prefersReduced = useReducedMotion();
  const chips: FilterChip[] = [];

  if (filters.categoryId !== undefined) {
    const matched = categories.find(
      (c) => c.categoryId === filters.categoryId
    );
    chips.push({
      key: `cat-${filters.categoryId}`,
      label: `Danh mục: ${matched ? matched.categoryName : `#${filters.categoryId}`}`,
      href: buildCatalogUrl({ categoryId: undefined }, filters),
    });
  }

  if (filters.q) {
    chips.push({
      key: `q-${filters.q}`,
      label: `Từ khóa: "${filters.q}"`,
      href: buildCatalogUrl({ q: undefined }, filters),
    });
  }

  if (filters.minPrice !== undefined || filters.maxPrice !== undefined) {
    let priceLabel = "Giá: ";
    if (filters.minPrice !== undefined && filters.maxPrice !== undefined) {
      priceLabel += `${formatVnd(filters.minPrice)} – ${formatVnd(filters.maxPrice)}`;
    } else if (filters.minPrice !== undefined) {
      priceLabel += `Từ ${formatVnd(filters.minPrice)}`;
    } else if (filters.maxPrice !== undefined) {
      priceLabel += `Đến ${formatVnd(filters.maxPrice)}`;
    }
    chips.push({
      key: `price-${filters.minPrice ?? 0}-${filters.maxPrice ?? "max"}`,
      label: priceLabel,
      href: buildCatalogUrl({ minPrice: undefined, maxPrice: undefined }, filters),
    });
  }

  if (filters.size) {
    chips.push({
      key: `size-${filters.size}`,
      label: `Size ${filters.size}`,
      href: buildCatalogUrl({ size: undefined }, filters),
    });
  }

  if (filters.sort !== "newest") {
    const sortLabel =
      SORT_OPTIONS.find((opt) => opt.value === filters.sort)?.label ||
      filters.sort;
    chips.push({
      key: `sort-${filters.sort}`,
      label: `Sắp xếp: ${sortLabel}`,
      href: buildCatalogUrl({ sort: "newest" }, filters),
    });
  }

  if (chips.length === 0) {
    return null;
  }

  return (
    <div
      data-testid="active-filter-chips"
      className="mb-5 flex flex-wrap items-center gap-2"
    >
      <AnimatePresence initial={false} mode="popLayout">
        {chips.map((chip) => (
          <motion.button
            key={chip.key}
            type="button"
            layout={!prefersReduced}
            initial={prefersReduced ? false : { opacity: 0, scale: 0.92 }}
            animate={{ opacity: 1, scale: 1 }}
            exit={prefersReduced ? undefined : { opacity: 0, scale: 0.9 }}
            transition={SM_SPRING}
            onClick={() => onNavigate(chip.href)}
            className="inline-flex items-center gap-1.5 rounded-full border border-[var(--sm-gold)]/45 bg-[var(--sm-gold-soft)] px-3 py-1 text-xs font-medium text-foreground transition-colors hover:border-[var(--sm-gold)]"
          >
            <span>{chip.label}</span>
            <X className="size-3.5 text-[var(--sm-gold)]" />
          </motion.button>
        ))}
      </AnimatePresence>

      <button
        type="button"
        onClick={() => onNavigate("/products")}
        className="px-2 py-1 text-xs font-medium text-[var(--sm-muted)] underline-offset-4 transition-colors hover:text-foreground hover:underline"
      >
        Xóa tất cả
      </button>
    </div>
  );
}
