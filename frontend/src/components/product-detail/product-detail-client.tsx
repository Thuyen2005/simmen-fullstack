"use client";

import { useEffect, useMemo, useRef, useState, type FormEvent } from "react";
import Link from "next/link";
import { useRouter } from "next/navigation";
import {
  Bell,
  Check,
  Heart,
  Minus,
  Plus,
  RefreshCw,
  Ruler,
  ShieldCheck,
  ShoppingBag,
  Star,
  Truck,
} from "lucide-react";
import { motion, useReducedMotion } from "motion/react";
import { toast } from "sonner";
import { ProductShowcaseGrid } from "@/components/home/product-showcase-grid";
import { SM_SPRING } from "@/components/motion/motion-config";
import { SheenButton } from "@/components/motion/sheen-button";
import { RecentlyViewedStrip } from "@/components/product/recently-viewed-strip";
import { ProductGallery } from "@/components/product-detail/product-gallery";
import { ProductTabs } from "@/components/product-detail/product-tabs";
import { SmartSizeModal } from "@/components/product-detail/smart-size-modal";
import { StickyBuyBar } from "@/components/product-detail/sticky-buy-bar";
import { useStorefront } from "@/components/providers/storefront-provider";
import { Button } from "@/components/ui/button";
import { Input } from "@/components/ui/input";
import { ApiClientError, apiFetch } from "@/lib/api-client";
import { formatVnd } from "@/lib/format";
import { recordRecentlyViewed } from "@/lib/recently-viewed";
import { useMounted } from "@/lib/use-mounted";
import { cn } from "@/lib/utils";
import type {
  ApiResponse,
  ProductDetailResponse,
  ProductVariantDto,
  StockAlertResponse,
} from "@/types/api";

interface ProductDetailClientProps {
  product: ProductDetailResponse;
}

export function ProductDetailClient({ product }: ProductDetailClientProps) {
  const router = useRouter();
  const mounted = useMounted();
  const rawPrefersReduced = useReducedMotion();
  const prefersReduced = mounted ? Boolean(rawPrefersReduced) : false;
  const { auth, wishlistIds, toggleWishlist, quickAddToCart } = useStorefront();

  const variants: ProductVariantDto[] = useMemo(
    () => product.variants || [],
    [product.variants]
  );
  const initialVariant =
    variants.find((v) => v.stock > 0) || variants[0] || null;
  const fallbackSizes =
    product.sizes && product.sizes.length > 0
      ? product.sizes
      : ["M", "L", "XL", "XXL"];

  const [selectedVariantId, setSelectedVariantId] = useState<number | null>(
    initialVariant?.variantId ?? null
  );
  const [selectedSize, setSelectedSize] = useState<string>(
    initialVariant?.size || fallbackSizes[0] || "M"
  );
  const [quantity, setQuantity] = useState(1);
  const [submitting, setSubmitting] = useState(false);
  const [buyingNow, setBuyingNow] = useState(false);
  const [sizeModalOpen, setSizeModalOpen] = useState(false);
  const [activeTab, setActiveTab] = useState("description");
  const [showStickyBar, setShowStickyBar] = useState(false);
  const [stockEmail, setStockEmail] = useState("");
  const [stockEmailTouched, setStockEmailTouched] = useState(false);
  const [stockSubmitting, setStockSubmitting] = useState(false);
  const [stockSubscribedMsg, setStockSubscribedMsg] = useState<string | null>(
    null
  );
  const [stockError, setStockError] = useState<string | null>(null);

  const primaryActionsRef = useRef<HTMLDivElement | null>(null);

  useEffect(() => {
    recordRecentlyViewed({
      productId: product.productId,
      productName: product.productName,
      price: product.price,
      stock: product.stock,
      sizes: product.sizes || [],
      image: product.image,
      categoryId: product.categoryId,
      categoryName: product.categoryName,
      inStock: product.inStock,
      createdAt: "",
    });
  }, [
    product.productId,
    product.productName,
    product.price,
    product.stock,
    product.sizes,
    product.image,
    product.categoryId,
    product.categoryName,
    product.inStock,
  ]);

  useEffect(() => {
    const el = primaryActionsRef.current;
    if (!el || typeof IntersectionObserver === "undefined") return;
    const observer = new IntersectionObserver(
      ([entry]) => {
        setShowStickyBar(!entry.isIntersecting && entry.boundingClientRect.top < 0);
      },
      { threshold: 0.1 }
    );
    observer.observe(el);
    return () => observer.disconnect();
  }, []);

  const distinctColors = useMemo(() => {
    const map = new Map<string, { name: string; hex: string }>();
    for (const v of variants) {
      const key = (v.colorName || "Tiêu chuẩn").toLowerCase();
      if (!map.has(key)) {
        map.set(key, {
          name: v.colorName || "Tiêu chuẩn",
          hex: v.colorHex || "#1c2029",
        });
      }
    }
    return Array.from(map.values());
  }, [variants]);

  const activeVariant =
    variants.find((v) => v.variantId === selectedVariantId) ||
    variants.find(
      (v) => v.size.toUpperCase() === selectedSize.toUpperCase()
    ) ||
    null;

  const selectedColorName = activeVariant?.colorName || distinctColors[0]?.name;
  const displayPrice = activeVariant?.effectivePrice ?? product.price;
  const availableStock = activeVariant ? activeVariant.stock : product.stock;
  const isWishlisted = mounted && wishlistIds.includes(product.productId);

  const selectColor = (colorName: string) => {
    const matching = variants.filter(
      (v) => v.colorName.toLowerCase() === colorName.toLowerCase()
    );
    const chosen =
      matching.find(
        (v) => v.size.toUpperCase() === selectedSize.toUpperCase() && v.stock > 0
      ) ||
      matching.find(
        (v) => v.size.toUpperCase() === selectedSize.toUpperCase()
      ) ||
      matching.find((v) => v.stock > 0) ||
      matching[0];
    if (chosen) {
      setSelectedVariantId(chosen.variantId);
      setSelectedSize(chosen.size);
      setQuantity(1);
      setStockSubscribedMsg(null);
      setStockError(null);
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
    setStockSubscribedMsg(null);
    setStockError(null);
  };

  const handleAddToCart = async () => {
    if (availableStock <= 0 || submitting) return;
    setSubmitting(true);
    try {
      await quickAddToCart(
        product.productId,
        selectedSize,
        activeVariant?.variantId ?? null,
        quantity
      );
    } finally {
      setSubmitting(false);
    }
  };

  const handleBuyNow = async () => {
    if (availableStock <= 0 || buyingNow) return;
    setBuyingNow(true);
    try {
      const ok = await quickAddToCart(
        product.productId,
        selectedSize,
        activeVariant?.variantId ?? null,
        quantity,
        { openDrawer: false }
      );
      if (ok) {
        router.push("/cart");
      }
    } finally {
      setBuyingNow(false);
    }
  };

  const resolvedStockEmail = stockEmailTouched
    ? stockEmail
    : stockEmail || (mounted ? auth?.user?.email || "" : "");

  const handleSubscribeStockAlert = async (e: FormEvent<HTMLFormElement>) => {
    e.preventDefault();
    if (stockSubmitting) return;
    const cleanEmail = resolvedStockEmail.trim();
    if (!/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(cleanEmail)) {
      setStockError("Vui lòng nhập địa chỉ email hợp lệ.");
      return;
    }

    setStockSubmitting(true);
    setStockError(null);
    try {
      const res = await apiFetch<ApiResponse<StockAlertResponse>>(
        `/api/v1/products/${product.productId}/stock-alerts`,
        {
          method: "POST",
          headers: { "Content-Type": "application/json" },
          body: JSON.stringify({
            email: cleanEmail,
            variantId: activeVariant?.variantId ?? null,
            size: selectedSize || null,
            colorName: selectedColorName || null,
          }),
        }
      );
      setStockSubscribedMsg(res.message);
      toast.success(res.message);
    } catch (err) {
      const msg =
        err instanceof ApiClientError
          ? err.message
          : "Không thể đăng ký thông báo lúc này.";
      setStockError(msg);
    } finally {
      setStockSubmitting(false);
    }
  };

  const jumpToReviews = () => {
    setActiveTab("reviews");
    document
      .getElementById("product-tabs")
      ?.scrollIntoView({ behavior: "smooth" });
  };

  return (
    <div className="mx-auto max-w-7xl px-4 py-8 sm:px-6 lg:py-12">
      {/* Breadcrumb */}
      <nav
        aria-label="Đường dẫn sản phẩm"
        className="mb-6 flex flex-wrap items-center gap-2 text-xs text-[var(--sm-muted)]"
      >
        <Link href="/" className="transition-colors hover:text-foreground">
          Trang chủ
        </Link>
        <span>/</span>
        <Link href="/products" className="transition-colors hover:text-foreground">
          Sản phẩm
        </Link>
        {product.categoryId ? (
          <>
            <span>/</span>
            <Link
              href={`/products?categoryId=${product.categoryId}`}
              className="transition-colors hover:text-foreground"
            >
              {product.categoryName}
            </Link>
          </>
        ) : null}
        <span>/</span>
        <span className="truncate font-medium text-foreground">
          {product.productName}
        </span>
      </nav>

      {/* Main 12-col Grid */}
      <div className="grid gap-10 lg:grid-cols-12 lg:gap-12">
        {/* Left: Gallery */}
        <div className="min-w-0 lg:col-span-6">
          <ProductGallery
            images={product.galleryImages}
            productName={product.productName}
          />
        </div>

        {/* Right: Purchase Panel */}
        <div className="min-w-0 space-y-6 lg:col-span-6">
          <div className="border-b border-[var(--sm-border)] pb-5">
            <span className="text-xs font-semibold tracking-[0.2em] text-[var(--sm-gold)] uppercase">
              {product.categoryName}
            </span>
            <h1 className="font-heading mt-2 text-2xl font-semibold tracking-tight text-foreground sm:text-3xl lg:text-[2.1rem]">
              {product.productName}
            </h1>

            <div className="mt-3 flex flex-wrap items-center justify-between gap-3">
              <p
                data-testid="pdp-price"
                className="sm-price text-2xl font-bold sm:text-3xl"
              >
                {formatVnd(displayPrice)}
              </p>

              <button
                type="button"
                onClick={jumpToReviews}
                className="inline-flex items-center gap-1.5 rounded-full border border-[var(--sm-border)] bg-[var(--sm-surface)] px-3 py-1 text-xs transition-colors hover:border-[var(--sm-gold)]"
              >
                <Star className="size-3.5 fill-[var(--sm-gold)] text-[var(--sm-gold)]" />
                <span className="sm-tabular font-semibold text-foreground">
                  {product.ratingStats.averageRating.toFixed(1)}
                </span>
                <span className="text-[var(--sm-muted)]">
                  ({product.ratingStats.totalReviews} đánh giá)
                </span>
              </button>
            </div>
          </div>

          {product.description ? (
            <p className="text-sm leading-relaxed text-[var(--sm-muted)]">
              {product.description}
            </p>
          ) : null}

          {/* Color swatches */}
          {distinctColors.length > 0 ? (
            <div className="space-y-2.5">
              <p className="text-xs font-medium text-foreground">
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
                      className={cn(
                        "inline-flex items-center gap-2 rounded-full border px-3.5 py-1.5 text-xs font-medium transition-colors",
                        active
                          ? "border-[var(--sm-gold)] bg-[var(--sm-gold-soft)] text-foreground"
                          : "border-[var(--sm-border)] bg-[var(--sm-surface)] text-[var(--sm-muted)] hover:border-foreground hover:text-foreground"
                      )}
                    >
                      <span
                        className="size-3.5 rounded-full border border-black/20"
                        style={{ backgroundColor: color.hex }}
                      />
                      <span>{color.name}</span>
                      {active ? <Check className="size-3.5 text-[var(--sm-gold)]" /> : null}
                    </button>
                  );
                })}
              </div>
            </div>
          ) : null}

          {/* Size selector + Smart Size Recommender trigger */}
          <div className="space-y-2.5">
            <div className="flex flex-wrap items-center justify-between gap-2 text-xs">
              <div className="flex items-center gap-2.5">
                <span className="font-medium text-foreground">
                  Kích cỡ:{" "}
                  <strong data-testid="pdp-selected-size">{selectedSize}</strong>
                </span>
                <span
                  data-testid="pdp-stock-label"
                  className={cn(
                    "sm-tabular",
                    availableStock > 0
                      ? "text-[var(--sm-muted)]"
                      : "font-semibold text-[var(--sm-crimson)]"
                  )}
                >
                  {availableStock > 0
                    ? `· Còn ${availableStock} sản phẩm`
                    : "· Tạm hết hàng"}
                </span>
              </div>

              <button
                type="button"
                data-testid="open-smart-size-btn"
                onClick={() => setSizeModalOpen(true)}
                className="inline-flex items-center gap-1.5 font-medium text-[var(--sm-gold)] underline-offset-4 hover:underline"
              >
                <Ruler className="size-3.5" />
                <span>Gợi ý chọn size &amp; Bảng size</span>
              </button>
            </div>

            <div className="flex flex-wrap gap-2">
              {fallbackSizes.map((size) => {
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
                        ? `${size} — Tạm hết hàng, bấm để đăng ký nhận thông báo`
                        : `Chọn size ${size}`
                    }
                    onClick={() => selectSize(size)}
                    className={cn(
                      "relative min-w-12 overflow-hidden rounded-xl border px-3.5 py-2 text-xs font-semibold transition-colors",
                      active
                        ? outOfStock
                          ? "border-[var(--sm-crimson)] bg-[var(--sm-crimson)]/10 text-[var(--sm-crimson)]"
                          : "border-[var(--sm-gold)] text-[#faf9f6] dark:text-[#0b0d11]"
                        : outOfStock
                          ? "border-dashed border-[var(--sm-border)] bg-[var(--sm-surface)] text-[var(--sm-muted)] opacity-70 hover:border-[var(--sm-crimson)]/60"
                          : "border-[var(--sm-border)] bg-[var(--sm-surface)] text-foreground hover:border-[var(--sm-gold)]"
                    )}
                  >
                    {active && !outOfStock ? (
                      prefersReduced ? (
                        <span className="absolute inset-0 bg-[var(--sm-obsidian)] dark:bg-[var(--sm-gold)]" />
                      ) : (
                        <motion.span
                          layoutId="pdp-size-pill"
                          transition={SM_SPRING}
                          className="absolute inset-0 bg-[var(--sm-obsidian)] dark:bg-[var(--sm-gold)]"
                        />
                      )
                    ) : null}
                    <span
                      className={cn(
                        "relative z-10",
                        outOfStock && "line-through decoration-[var(--sm-crimson)]/75"
                      )}
                    >
                      {size}
                    </span>
                  </button>
                );
              })}
            </div>
          </div>

          {/* Quantity + Actions */}
          <div ref={primaryActionsRef} className="space-y-3 pt-2">
            <div className="flex flex-wrap items-center gap-2.5 sm:gap-3">
              <div className="inline-flex h-11 shrink-0 items-center rounded-full border border-[var(--sm-border)] bg-[var(--sm-surface)] px-1">
                <button
                  type="button"
                  aria-label="Giảm số lượng"
                  onClick={() => setQuantity((q) => Math.max(1, q - 1))}
                  disabled={quantity <= 1}
                  className="inline-flex size-8 items-center justify-center text-foreground disabled:opacity-40 sm:size-9"
                >
                  <Minus className="size-4" />
                </button>
                <span className="sm-tabular min-w-7 text-center text-sm font-semibold sm:min-w-8">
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
                  className="inline-flex size-8 items-center justify-center text-foreground disabled:opacity-40 sm:size-9"
                >
                  <Plus className="size-4" />
                </button>
              </div>

              <SheenButton
                variant="obsidian"
                disabled={submitting || availableStock <= 0}
                onClick={() => void handleAddToCart()}
                data-testid="pdp-add-to-cart"
                className="h-11 min-w-[180px] flex-1 whitespace-nowrap px-4 sm:px-6"
              >
                <ShoppingBag className="size-4 shrink-0" />
                <span>
                  {submitting
                    ? "Đang thêm..."
                    : availableStock > 0
                      ? "Thêm vào giỏ hàng"
                      : "Tạm hết hàng"}
                </span>
              </SheenButton>

              <button
                type="button"
                onClick={() => void toggleWishlist(product.productId)}
                aria-label={
                  isWishlisted ? "Bỏ khỏi yêu thích" : "Thêm vào yêu thích"
                }
                className={cn(
                  "inline-flex size-11 shrink-0 items-center justify-center rounded-full border border-[var(--sm-border)] bg-[var(--sm-surface)] transition-colors hover:border-[var(--sm-gold)]",
                  isWishlisted
                    ? "text-[var(--sm-crimson)]"
                    : "text-[var(--sm-muted)] hover:text-foreground"
                )}
              >
                <Heart
                  className={cn("size-4.5", isWishlisted && "fill-current")}
                  strokeWidth={1.7}
                />
              </button>
            </div>

            <SheenButton
              variant="outline"
              disabled={buyingNow || availableStock <= 0}
              onClick={() => void handleBuyNow()}
              className="h-11 w-full border-[var(--sm-gold)]/55 font-semibold hover:bg-[var(--sm-gold-soft)]"
            >
              <span>{buyingNow ? "Đang chuyển giỏ hàng..." : "Mua ngay"}</span>
            </SheenButton>
          </div>

          {availableStock <= 0 ? (
            <form
              onSubmit={handleSubscribeStockAlert}
              data-testid="stock-alert-form"
              className="space-y-3 rounded-2xl border border-[var(--sm-gold)]/35 bg-[var(--sm-surface)] p-4"
            >
              <div className="flex items-start gap-2.5">
                <Bell className="mt-0.5 size-4 shrink-0 text-[var(--sm-gold)]" />
                <div>
                  <p className="text-xs font-semibold tracking-wider text-foreground uppercase">
                    Thông báo khi có size {selectedSize}
                  </p>
                  <p className="mt-0.5 text-xs text-[var(--sm-muted)]">
                    Để lại email để SIMMEN báo ngay khi đợt may tiếp theo về kho.
                  </p>
                </div>
              </div>

              {stockSubscribedMsg ? (
                <p
                  data-testid="stock-alert-success"
                  className="rounded-xl border border-emerald-500/30 bg-emerald-500/10 px-3 py-2 text-xs font-medium text-emerald-700 dark:text-emerald-300"
                >
                  {stockSubscribedMsg}
                </p>
              ) : (
                <div className="flex flex-col gap-2 sm:flex-row">
                  <Input
                    type="email"
                    value={resolvedStockEmail}
                    onChange={(e) => {
                      setStockEmailTouched(true);
                      setStockEmail(e.target.value);
                      if (stockError) setStockError(null);
                    }}
                    placeholder="email@cuaban.vn"
                    aria-label="Email nhận thông báo khi có hàng"
                    className="h-10 rounded-full bg-background text-sm"
                  />
                  <Button
                    type="submit"
                    disabled={stockSubmitting}
                    className="h-10 shrink-0 rounded-full bg-[var(--sm-gold)] px-5 text-xs font-semibold text-[#0b0d11] hover:opacity-90"
                  >
                    {stockSubmitting ? "Đang lưu..." : "Nhận thông báo"}
                  </Button>
                </div>
              )}

              {stockError ? (
                <p className="text-xs text-destructive">{stockError}</p>
              ) : null}
            </form>
          ) : null}

          {/* Service guarantees */}
          <div className="grid gap-3 rounded-2xl border border-[var(--sm-border)] bg-[var(--sm-surface)] p-4 text-xs sm:grid-cols-3">
            <div className="flex items-center gap-2.5">
              <Truck className="size-4 shrink-0 text-[var(--sm-gold)]" />
              <span>Freeship đơn từ 500.000₫</span>
            </div>
            <div className="flex items-center gap-2.5">
              <RefreshCw className="size-4 shrink-0 text-[var(--sm-gold)]" />
              <span>Đổi trả linh hoạt 30 ngày</span>
            </div>
            <div className="flex items-center gap-2.5">
              <ShieldCheck className="size-4 shrink-0 text-[var(--sm-gold)]" />
              <span>Kiểm hàng trước thanh toán</span>
            </div>
          </div>
        </div>
      </div>

      {/* Tabs */}
      <ProductTabs
        productId={product.productId}
        productName={product.productName}
        categoryName={product.categoryName}
        description={product.description}
        selectedSku={activeVariant?.sku}
        initialRatingStats={product.ratingStats}
        initialReviews={product.reviews}
        activeTab={activeTab}
        onTabChange={setActiveTab}
      />

      {/* Related Products */}
      {product.relatedProducts && product.relatedProducts.length > 0 ? (
        <div className="mt-8 border-t border-[var(--sm-border)]">
          <ProductShowcaseGrid
            eyebrow="GỢI Ý PHỐI ĐỒ"
            title="Thiết kế cùng phong cách"
            products={product.relatedProducts}
            viewAllHref={
              product.categoryId
                ? `/products?categoryId=${product.categoryId}`
                : "/products"
            }
          />
        </div>
      ) : null}

      <RecentlyViewedStrip excludeProductId={product.productId} />

      <SmartSizeModal
        open={sizeModalOpen}
        onOpenChange={setSizeModalOpen}
        availableSizes={fallbackSizes}
        onApplySize={(size) => selectSize(size)}
      />

      <StickyBuyBar
        visible={showStickyBar}
        productName={product.productName}
        image={product.image}
        selectedSize={selectedSize}
        selectedColor={selectedColorName}
        displayPrice={displayPrice}
        availableStock={availableStock}
        submitting={submitting}
        onAddToCart={() => void handleAddToCart()}
      />
    </div>
  );
}
