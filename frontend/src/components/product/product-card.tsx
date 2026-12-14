"use client";

import { useState } from "react";
import Link from "next/link";
import { Eye, Heart, Loader2 } from "lucide-react";
import { motion, useReducedMotion } from "motion/react";
import { useStorefront } from "@/components/providers/storefront-provider";
import { SimmenImage } from "@/components/shared/simmen-image";
import { formatVnd } from "@/lib/format";
import { useMounted } from "@/lib/use-mounted";
import { cn } from "@/lib/utils";
import type { ProductSummaryDto } from "@/types/api";

interface ProductCardProps {
  product: ProductSummaryDto;
  badgeLabel?: string;
  onQuickView?: (productId: number) => void;
}

export function ProductCard({
  product,
  badgeLabel,
  onQuickView,
}: ProductCardProps) {
  const mounted = useMounted();
  const rawPrefersReduced = useReducedMotion();
  const prefersReduced = mounted ? Boolean(rawPrefersReduced) : false;
  const { wishlistIds, toggleWishlist, quickAddToCart } = useStorefront();
  const [addingSize, setAddingSize] = useState<string | null>(null);

  const isWishlisted = mounted && wishlistIds.includes(product.productId);
  const sizes =
    product.sizes && product.sizes.length > 0
      ? product.sizes.slice(0, 4)
      : ["M", "L", "XL"];

  const handleQuickAdd = async (size: string) => {
    if (!product.inStock || addingSize) return;
    setAddingSize(size);
    try {
      await quickAddToCart(product.productId, size, null, 1);
    } finally {
      setAddingSize(null);
    }
  };

  return (
    <article
      data-testid={`product-card-${product.productId}`}
      className="group flex flex-col"
    >
      {/* Image Frame 4:5 */}
      <div className="relative aspect-[4/5] overflow-hidden rounded-2xl border border-[var(--sm-border)] bg-[var(--sm-surface)]">
        <Link
          href={`/products/${product.productId}`}
          className="relative block size-full"
          aria-label={product.productName}
        >
          <SimmenImage
            src={product.image}
            alt={product.productName}
            fill
            sizes="(max-width: 640px) 50vw, (max-width: 1024px) 33vw, 25vw"
            className="object-cover transition-transform duration-500 ease-out group-hover:scale-[1.04]"
          />
        </Link>

        {/* Top-left Status Badge */}
        {!product.inStock ? (
          <span className="absolute top-3 left-3 rounded-full bg-[var(--sm-crimson)] px-2.5 py-1 text-[10px] font-semibold tracking-wider text-white uppercase">
            Hết hàng
          </span>
        ) : badgeLabel ? (
          <span className="absolute top-3 left-3 rounded-full border border-[var(--sm-gold)]/35 bg-[var(--sm-surface)]/90 px-2.5 py-1 text-[10px] font-semibold tracking-wider text-[var(--sm-gold)] uppercase backdrop-blur-sm">
            {badgeLabel}
          </span>
        ) : null}

        {/* Top-right Wishlist Button */}
        <motion.button
          type="button"
          whileTap={prefersReduced ? undefined : { scale: 0.85 }}
          onClick={() => void toggleWishlist(product.productId)}
          aria-label={
            isWishlisted
              ? `Bỏ thích ${product.productName}`
              : `Yêu thích ${product.productName}`
          }
          className={cn(
            "absolute top-3 right-3 inline-flex size-8 items-center justify-center rounded-full border border-[var(--sm-border)] bg-[var(--sm-surface)]/90 backdrop-blur-sm transition-colors",
            isWishlisted
              ? "text-[var(--sm-crimson)]"
              : "text-[var(--sm-muted)] hover:text-foreground"
          )}
        >
          <Heart
            className={cn("size-4", isWishlisted && "fill-current")}
            strokeWidth={1.7}
          />
        </motion.button>

        {/* Desktop Hover Quick-Add Size + Quick View Bar */}
        <div className="pointer-events-none absolute inset-x-2.5 bottom-2.5 hidden translate-y-2 opacity-0 transition-all duration-300 group-focus-within:pointer-events-auto group-focus-within:translate-y-0 group-focus-within:opacity-100 group-hover:pointer-events-auto group-hover:translate-y-0 group-hover:opacity-100 md:block">
          <div className="flex items-center justify-between gap-1.5 rounded-xl border border-[var(--sm-border)] bg-[var(--sm-surface)]/94 p-1.5 shadow-md backdrop-blur-md">
            <div className="flex flex-wrap items-center gap-1">
              {product.inStock ? (
                sizes.map((size) => (
                  <button
                    key={size}
                    type="button"
                    disabled={addingSize !== null}
                    onClick={() => void handleQuickAdd(size)}
                    aria-label={`Thêm nhanh ${product.productName} size ${size}`}
                    className="inline-flex h-7 min-w-7 items-center justify-center rounded-lg border border-[var(--sm-border)] bg-background/70 px-2 text-[11px] font-semibold text-foreground transition-colors hover:border-[var(--sm-gold)] hover:bg-[var(--sm-obsidian)] hover:text-[#faf9f6] dark:hover:bg-[var(--sm-gold)] dark:hover:text-[#0b0d11]"
                  >
                    {addingSize === size ? (
                      <Loader2 className="size-3 animate-spin" />
                    ) : (
                      size
                    )}
                  </button>
                ))
              ) : (
                <span className="px-2 text-[11px] text-[var(--sm-muted)]">
                  Tạm hết hàng
                </span>
              )}
            </div>

            {onQuickView ? (
              <button
                type="button"
                onClick={() => onQuickView(product.productId)}
                aria-label={`Xem nhanh ${product.productName}`}
                className="inline-flex size-7 shrink-0 items-center justify-center rounded-lg border border-[var(--sm-border)] bg-background/70 text-foreground transition-colors hover:border-[var(--sm-gold)] hover:text-[var(--sm-gold)]"
              >
                <Eye className="size-3.5" strokeWidth={1.7} />
              </button>
            ) : null}
          </div>
        </div>
      </div>

      {/* Product Body */}
      <div className="mt-3 flex flex-1 flex-col justify-between gap-2 px-0.5">
        <div>
          <p className="text-[11px] font-medium tracking-[0.16em] text-[var(--sm-muted)] uppercase">
            {product.categoryName}
          </p>
          <Link
            href={`/products/${product.productId}`}
            className="mt-1 line-clamp-2 min-h-[2.6rem] text-sm font-medium leading-snug text-foreground transition-colors hover:text-[var(--sm-gold)]"
          >
            {product.productName}
          </Link>
        </div>

        <div className="flex items-center justify-between gap-2">
          <span className="sm-price text-base font-semibold">
            {formatVnd(product.price)}
          </span>
          <span className="text-[11px] text-[var(--sm-muted)]">
            {product.inStock ? `${sizes.join(" · ")}` : "Liên hệ"}
          </span>
        </div>

        {/* Mobile Quick Action Row */}
        <div className="flex items-center justify-between gap-1.5 pt-1 md:hidden">
          {product.inStock ? (
            <div className="flex flex-wrap gap-1">
              {sizes.slice(0, 3).map((size) => (
                <button
                  key={size}
                  type="button"
                  disabled={addingSize !== null}
                  onClick={() => void handleQuickAdd(size)}
                  className="inline-flex h-7 min-w-7 items-center justify-center rounded-md border border-[var(--sm-border)] bg-[var(--sm-surface)] px-2 text-[11px] font-medium text-foreground"
                >
                  {addingSize === size ? "..." : `+${size}`}
                </button>
              ))}
            </div>
          ) : (
            <span className="text-[11px] text-[var(--sm-muted)]">Hết hàng</span>
          )}
          {onQuickView ? (
            <button
              type="button"
              onClick={() => onQuickView(product.productId)}
              aria-label={`Xem nhanh ${product.productName}`}
              className="inline-flex h-7 items-center gap-1 rounded-md border border-[var(--sm-border)] px-2 text-[11px] font-medium text-[var(--sm-muted)]"
            >
              <Eye className="size-3" />
              <span>Xem</span>
            </button>
          ) : null}
        </div>
      </div>
    </article>
  );
}
