"use client";

import { AnimatePresence, motion, useReducedMotion } from "motion/react";
import { ShoppingBag } from "lucide-react";
import { SheenButton } from "@/components/motion/sheen-button";
import { SM_EASE } from "@/components/motion/motion-config";
import { SimmenImage } from "@/components/shared/simmen-image";
import { formatVnd } from "@/lib/format";

interface StickyBuyBarProps {
  visible: boolean;
  productName: string;
  image: string;
  selectedSize: string;
  selectedColor?: string;
  displayPrice: number;
  availableStock: number;
  submitting: boolean;
  onAddToCart: () => void;
}

export function StickyBuyBar({
  visible,
  productName,
  image,
  selectedSize,
  selectedColor,
  displayPrice,
  availableStock,
  submitting,
  onAddToCart,
}: StickyBuyBarProps) {
  const prefersReduced = useReducedMotion();

  return (
    <AnimatePresence>
      {visible ? (
        <motion.div
          data-testid="sticky-buy-bar"
          data-no-print="true"
          initial={prefersReduced ? false : { y: 40, opacity: 0 }}
          animate={{ y: 0, opacity: 1 }}
          exit={prefersReduced ? undefined : { y: 40, opacity: 0 }}
          transition={{ duration: 0.28, ease: SM_EASE }}
          className="fixed inset-x-0 bottom-16 z-30 border-t border-[var(--sm-border)] bg-[var(--sm-surface)]/95 shadow-xl backdrop-blur-md md:bottom-0"
        >
          <div className="mx-auto flex max-w-7xl items-center justify-between gap-3 px-4 py-2.5 sm:px-6">
            <div className="flex min-w-0 items-center gap-3">
              <div className="relative hidden size-11 shrink-0 overflow-hidden rounded-lg border border-[var(--sm-border)] sm:block">
                <SimmenImage
                  src={image}
                  alt={productName}
                  fill
                  sizes="44px"
                  className="object-cover"
                />
              </div>
              <div className="min-w-0">
                <p className="truncate text-sm font-medium text-foreground">
                  {productName}
                </p>
                <p className="text-xs text-[var(--sm-muted)]">
                  Size <strong className="text-foreground">{selectedSize}</strong>
                  {selectedColor ? ` · ${selectedColor}` : ""}
                </p>
              </div>
            </div>

            <div className="flex shrink-0 items-center gap-3 sm:gap-4">
              <span className="sm-price text-base font-bold sm:text-lg">
                {formatVnd(displayPrice)}
              </span>
              <SheenButton
                variant="obsidian"
                disabled={submitting || availableStock <= 0}
                onClick={onAddToCart}
                className="px-4 py-2 text-xs sm:px-6 sm:py-2.5 sm:text-sm"
              >
                <ShoppingBag className="size-4" />
                <span>
                  {submitting
                    ? "Đang thêm..."
                    : availableStock > 0
                      ? "Thêm vào giỏ"
                      : "Hết hàng"}
                </span>
              </SheenButton>
            </div>
          </div>
        </motion.div>
      ) : null}
    </AnimatePresence>
  );
}
