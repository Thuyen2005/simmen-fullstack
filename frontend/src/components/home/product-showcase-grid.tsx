"use client";

import { useState } from "react";
import dynamic from "next/dynamic";
import Link from "next/link";
import { ChevronRight } from "lucide-react";
import { StaggerGrid, StaggerItem } from "@/components/motion/stagger-grid";
import { ProductCard } from "@/components/product/product-card";
import type { ProductSummaryDto } from "@/types/api";

const ProductQuickViewDialog = dynamic(
  () =>
    import("@/components/product/quick-view-dialog").then(
      (mod) => mod.ProductQuickViewDialog
    ),
  { ssr: false }
);

interface ProductShowcaseGridProps {
  id?: string;
  eyebrow: string;
  title: string;
  viewAllHref?: string;
  viewAllLabel?: string;
  products: ProductSummaryDto[];
  badgeLabel?: string;
}

export function ProductShowcaseGrid({
  id,
  eyebrow,
  title,
  viewAllHref = "/products",
  viewAllLabel = "Xem tất cả",
  products,
  badgeLabel,
}: ProductShowcaseGridProps) {
  const [quickViewId, setQuickViewId] = useState<number | null>(null);

  if (products.length === 0) {
    return null;
  }

  return (
    <section id={id} className="mx-auto max-w-7xl px-4 py-14 sm:px-6 lg:py-20">
      <div className="mb-8 flex flex-col justify-between gap-4 sm:flex-row sm:items-end">
        <div>
          <span className="text-xs font-semibold tracking-[0.22em] text-[var(--sm-gold)] uppercase">
            {eyebrow}
          </span>
          <h2 className="font-heading mt-2 text-2xl font-semibold tracking-tight text-foreground sm:text-3xl">
            {title}
          </h2>
        </div>

        <Link
          href={viewAllHref}
          className="inline-flex items-center gap-1.5 text-sm font-medium text-foreground underline-offset-4 transition-colors hover:text-[var(--sm-gold)] hover:underline"
        >
          <span>{viewAllLabel}</span>
          <ChevronRight className="size-4" strokeWidth={1.6} />
        </Link>
      </div>

      <StaggerGrid className="grid grid-cols-2 gap-x-4 gap-y-8 sm:gap-x-6 lg:grid-cols-4">
        {products.map((product) => (
          <StaggerItem key={product.productId}>
            <ProductCard
              product={product}
              badgeLabel={badgeLabel}
              onQuickView={(pid) => setQuickViewId(pid)}
            />
          </StaggerItem>
        ))}
      </StaggerGrid>

      {quickViewId !== null ? (
        <ProductQuickViewDialog
          productId={quickViewId}
          open={true}
          onOpenChange={(open) => {
            if (!open) setQuickViewId(null);
          }}
        />
      ) : null}
    </section>
  );
}
