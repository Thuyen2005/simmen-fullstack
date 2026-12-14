"use client";

import { useEffect, useState } from "react";
import Link from "next/link";
import { Check, ChevronRight, Minus, Plus, RefreshCw, ShoppingBag } from "lucide-react";
import { Button } from "@/components/ui/button";
import {
  Dialog,
  DialogContent,
  DialogDescription,
  DialogHeader,
  DialogTitle,
} from "@/components/ui/dialog";
import { SheenButton } from "@/components/motion/sheen-button";
import { useStorefront } from "@/components/providers/storefront-provider";
import { BrandLoader } from "@/components/shared/brand-loader";
import { SimmenImage } from "@/components/shared/simmen-image";
import { formatVnd } from "@/lib/format";
import type {
  ApiResponse,
  ProductQuickViewDto,
  ProductVariantDto,
} from "@/types/api";

interface QuickViewDialogProps {
  productId: number | null;
  open: boolean;
  onOpenChange: (open: boolean) => void;
}

export function ProductQuickViewDialog({
  productId,
  open,
  onOpenChange,
}: QuickViewDialogProps) {
  const { quickAddToCart } = useStorefront();
  const [data, setData] = useState<ProductQuickViewDto | null>(null);
  const [loadedProductId, setLoadedProductId] = useState<number | null>(null);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [retryTick, setRetryTick] = useState(0);
  const [selectedVariantId, setSelectedVariantId] = useState<number | null>(
    null
  );
  const [selectedSize, setSelectedSize] = useState<string>("M");
  const [quantity, setQuantity] = useState<number>(1);
  const [submitting, setSubmitting] = useState(false);

  useEffect(() => {
    if (!open || !productId) {
      return;
    }
    const controller = new AbortController();
    async function load() {
      setLoading(true);
      setError(null);
      setQuantity(1);
      try {
        const res = await fetch(`/api/v1/products/${productId}/quick-view`, {
          signal: controller.signal,
        });
        if (!res.ok) {
          throw new Error("Không thể tải thông tin sản phẩm.");
        }
        const wrapped = (await res.json()) as ApiResponse<ProductQuickViewDto>;
        const json = wrapped.data;
        setData(json);
        setLoadedProductId(productId);
        const variants = json.variants || [];
        const firstInStock =
          variants.find((v) => v.stock > 0) || variants[0] || null;
        setSelectedVariantId(firstInStock ? firstInStock.variantId : null);
        setSelectedSize(
          firstInStock?.size || (json.sizes && json.sizes[0]) || "M"
        );
      } catch (err) {
        if ((err as Error).name !== "AbortError") {
          setError("Không thể tải xem nhanh sản phẩm. Vui lòng thử lại.");
          setLoadedProductId(productId);
        }
      } finally {
        setLoading(false);
      }
    }
    void load();
    return () => controller.abort();
  }, [open, productId, retryTick]);

  const isStaleProduct = productId !== null && loadedProductId !== productId;
  const activeData = !isStaleProduct ? data : null;

  const variants: ProductVariantDto[] = activeData?.variants || [];
  const activeVariant =
    variants.find((v) => v.variantId === selectedVariantId) ||
    variants.find(
      (v) => v.size.toUpperCase() === selectedSize.toUpperCase()
    ) ||
    null;

  const displayPrice = activeVariant?.effectivePrice ?? activeData?.price ?? 0;
  const availableStock = activeVariant ? activeVariant.stock : activeData?.stock ?? 0;

  const distinctColors = Array.from(
    new Map(
      variants.map((v) => [
        v.colorName.toLowerCase(),
        { name: v.colorName, hex: v.colorHex },
      ])
    ).values()
  );

  const selectedColorName = activeVariant?.colorName || distinctColors[0]?.name;

  const selectColor = (colorName: string) => {
    const matching = variants.filter(
      (v) => v.colorName.toLowerCase() === colorName.toLowerCase()
    );
    const sameSize =
      matching.find(
        (v) => v.size.toUpperCase() === selectedSize.toUpperCase()
      ) ||
      matching.find((v) => v.stock > 0) ||
      matching[0];
    if (sameSize) {
      setSelectedVariantId(sameSize.variantId);
      setSelectedSize(sameSize.size);
      setQuantity(1);
    }
  };

  const selectSize = (size: string) => {
    setSelectedSize(size);
    const match =
      variants.find(
        (v) =>
          v.size.toUpperCase() === size.toUpperCase() &&
          (!selectedColorName ||
            v.colorName.toLowerCase() === selectedColorName.toLowerCase())
      ) || variants.find((v) => v.size.toUpperCase() === size.toUpperCase());
    if (match) {
      setSelectedVariantId(match.variantId);
    }
    setQuantity(1);
  };

  const handleAdd = async () => {
    if (!activeData || availableStock <= 0) return;
    setSubmitting(true);
    try {
      const ok = await quickAddToCart(
        activeData.productId,
        selectedSize,
        activeVariant?.variantId ?? null,
        quantity
      );
      if (ok) {
        onOpenChange(false);
      }
    } finally {
      setSubmitting(false);
    }
  };

  const sizeList =
    activeData?.sizes && activeData.sizes.length > 0
      ? activeData.sizes
      : ["M", "L", "XL", "XXL"];

  return (
    <Dialog open={open} onOpenChange={onOpenChange}>
      <DialogContent className="max-h-[90dvh] max-w-2xl overflow-y-auto p-0 sm:max-w-2xl">
        <DialogHeader className="sr-only">
          <DialogTitle>
            {activeData ? activeData.productName : "Xem nhanh sản phẩm"}
          </DialogTitle>
          <DialogDescription>
            Chọn màu sắc, kích cỡ và thêm nhanh vào giỏ hàng SIMMEN
          </DialogDescription>
        </DialogHeader>

        {(loading || isStaleProduct) && !error ? (
          <div className="p-10">
            <BrandLoader label="Đang tải thông tin sản phẩm..." />
          </div>
        ) : error || !activeData ? (
          <div className="p-8 text-center">
            <p className="text-sm text-[var(--sm-crimson)]">
              {error || "Không tìm thấy sản phẩm."}
            </p>
            <Button
              type="button"
              variant="outline"
              size="sm"
              data-testid="quick-view-retry"
              onClick={() => {
                setError(null);
                setLoadedProductId(null);
                setRetryTick((n) => n + 1);
              }}
              className="mt-4 rounded-full"
            >
              <RefreshCw className="size-3.5" />
              Thử lại
            </Button>
          </div>
        ) : (
          <div className="grid sm:grid-cols-12">
            <div className="relative aspect-[4/3] bg-muted sm:col-span-5 sm:aspect-auto sm:min-h-[380px]">
              <SimmenImage
                src={activeData.image}
                alt={activeData.productName}
                fill
                sizes="(max-width: 640px) 100vw, 280px"
                className="object-cover"
              />
            </div>

            <div className="flex flex-col justify-between p-6 sm:col-span-7">
              <div className="space-y-4">
                <div>
                  <span className="text-[11px] font-medium tracking-[0.18em] text-[var(--sm-gold)] uppercase">
                    {activeData.categoryName}
                  </span>
                  <h3 className="font-heading mt-1 text-xl font-semibold leading-snug text-foreground">
                    {activeData.productName}
                  </h3>
                  <p className="sm-price mt-2 text-xl font-bold">
                    {formatVnd(displayPrice)}
                  </p>
                </div>

                {activeData.description ? (
                  <p className="line-clamp-3 text-sm leading-relaxed text-[var(--sm-muted)]">
                    {activeData.description}
                  </p>
                ) : null}

                {distinctColors.length > 1 ? (
                  <div>
                    <p className="mb-2 text-xs font-medium text-foreground">
                      Màu sắc:{" "}
                      <span className="text-[var(--sm-muted)]">
                        {selectedColorName}
                      </span>
                    </p>
                    <div className="flex flex-wrap gap-2">
                      {distinctColors.map((color) => {
                        const active =
                          selectedColorName?.toLowerCase() ===
                          color.name.toLowerCase();
                        return (
                          <button
                            key={color.name}
                            type="button"
                            onClick={() => selectColor(color.name)}
                            aria-label={`Chọn màu ${color.name}`}
                            className={`inline-flex items-center gap-1.5 rounded-full border px-3 py-1 text-xs transition-colors ${
                              active
                                ? "border-[var(--sm-gold)] bg-[var(--sm-gold-soft)] font-medium text-foreground"
                                : "border-[var(--sm-border)] text-[var(--sm-muted)] hover:border-foreground"
                            }`}
                          >
                            <span
                              className="size-3 rounded-full border border-black/15"
                              style={{ backgroundColor: color.hex }}
                            />
                            <span>{color.name}</span>
                            {active ? <Check className="size-3" /> : null}
                          </button>
                        );
                      })}
                    </div>
                  </div>
                ) : null}

                <div>
                  <div className="mb-2 flex items-center justify-between text-xs">
                    <span className="font-medium text-foreground">
                      Kích cỡ: {selectedSize}
                    </span>
                    <span
                      className={
                        availableStock > 0
                          ? "text-[var(--sm-muted)]"
                          : "font-medium text-[var(--sm-crimson)]"
                      }
                    >
                      {availableStock > 0
                        ? `Còn ${availableStock} sản phẩm`
                        : "Tạm hết hàng"}
                    </span>
                  </div>
                  <div className="flex flex-wrap gap-2">
                    {sizeList.map((size) => {
                      const variantForSize = variants.find(
                        (v) =>
                          v.size.toUpperCase() === size.toUpperCase() &&
                          (!selectedColorName ||
                            v.colorName.toLowerCase() ===
                              selectedColorName.toLowerCase())
                      );
                      const outOfStock = variantForSize
                        ? variantForSize.stock <= 0
                        : false;
                      const active =
                        selectedSize.toUpperCase() === size.toUpperCase();
                      return (
                        <button
                          key={size}
                          type="button"
                          aria-label={
                            outOfStock
                              ? `${size} — Tạm hết hàng`
                              : `Chọn size ${size}`
                          }
                          onClick={() => selectSize(size)}
                          className={`min-w-11 rounded-lg border px-3 py-1.5 text-xs font-medium transition-all ${
                            active
                              ? outOfStock
                                ? "border-[var(--sm-crimson)] bg-[var(--sm-crimson)]/10 text-[var(--sm-crimson)]"
                                : "border-[var(--sm-gold)] bg-[var(--sm-obsidian)] text-[#faf9f6] dark:bg-[var(--sm-gold)] dark:text-[#0b0d11]"
                              : outOfStock
                                ? "border-dashed border-[var(--sm-border)] text-[var(--sm-muted)] opacity-70 hover:border-[var(--sm-crimson)]/60"
                                : "border-[var(--sm-border)] text-foreground hover:border-[var(--sm-gold)]"
                          }`}
                        >
                          <span
                            className={
                              outOfStock
                                ? "line-through decoration-[var(--sm-crimson)]/75"
                                : undefined
                            }
                          >
                            {size}
                          </span>
                        </button>
                      );
                    })}
                  </div>
                </div>

                <div className="flex items-center gap-3 pt-1">
                  <span className="text-xs font-medium text-foreground">
                    Số lượng
                  </span>
                  <div className="inline-flex items-center rounded-full border border-[var(--sm-border)]">
                    <button
                      type="button"
                      aria-label="Giảm số lượng"
                      onClick={() => setQuantity((q) => Math.max(1, q - 1))}
                      disabled={quantity <= 1}
                      className="inline-flex size-8 items-center justify-center text-foreground disabled:opacity-40"
                    >
                      <Minus className="size-3.5" />
                    </button>
                    <span className="sm-tabular min-w-8 text-center text-xs font-semibold">
                      {quantity}
                    </span>
                    <button
                      type="button"
                      aria-label="Tăng số lượng"
                      onClick={() =>
                        setQuantity((q) =>
                          Math.min(Math.max(1, availableStock), q + 1)
                        )
                      }
                      disabled={quantity >= availableStock}
                      className="inline-flex size-8 items-center justify-center text-foreground disabled:opacity-40"
                    >
                      <Plus className="size-3.5" />
                    </button>
                  </div>
                </div>
              </div>

              <div className="mt-6 space-y-3 border-t border-[var(--sm-border)] pt-4">
                <SheenButton
                  variant="obsidian"
                  disabled={submitting || availableStock <= 0}
                  onClick={handleAdd}
                  className="w-full"
                >
                  <ShoppingBag className="size-4" />
                  <span>
                    {submitting
                      ? "Đang thêm..."
                      : availableStock > 0
                        ? "Thêm vào giỏ hàng"
                        : "Tạm hết hàng"}
                  </span>
                </SheenButton>

                <Link
                  href={`/products/${activeData.productId}`}
                  onClick={() => onOpenChange(false)}
                  className="inline-flex w-full items-center justify-center gap-1.5 text-xs font-medium text-[var(--sm-muted)] transition-colors hover:text-[var(--sm-gold)]"
                >
                  <span>Xem đầy đủ thông tin &amp; bảng size</span>
                  <ChevronRight className="size-3.5" strokeWidth={1.6} />
                </Link>
              </div>
            </div>
          </div>
        )}
      </DialogContent>
    </Dialog>
  );
}
