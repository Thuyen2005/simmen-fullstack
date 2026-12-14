"use client";

import { useState } from "react";
import dynamic from "next/dynamic";
import Link from "next/link";
import {
  AlertTriangle,
  ChevronRight,
  Gift,
  Minus,
  Plus,
  RefreshCw,
  ShieldCheck,
  Trash2,
  X,
} from "lucide-react";
import { FreeshipProgressBar } from "@/components/cart/freeship-progress-bar";
import { SheenLink } from "@/components/motion/sheen-button";
import { ProductCard } from "@/components/product/product-card";
import { RecentlyViewedStrip } from "@/components/product/recently-viewed-strip";
import { useStorefront } from "@/components/providers/storefront-provider";
import { BrandLoader } from "@/components/shared/brand-loader";
import { EmptyState } from "@/components/shared/empty-state";
import { SimmenImage } from "@/components/shared/simmen-image";
import { Button } from "@/components/ui/button";
import {
  Dialog,
  DialogContent,
  DialogDescription,
  DialogFooter,
  DialogHeader,
  DialogTitle,
} from "@/components/ui/dialog";
import { formatVnd } from "@/lib/format";
import { useMounted } from "@/lib/use-mounted";
import type { ProductSummaryDto } from "@/types/api";

const ProductQuickViewDialog = dynamic(
  () =>
    import("@/components/product/quick-view-dialog").then(
      (mod) => mod.ProductQuickViewDialog
    ),
  { ssr: false }
);

interface CartPageViewProps {
  upsellProducts: ProductSummaryDto[];
}

export function CartPageView({ upsellProducts }: CartPageViewProps) {
  const mounted = useMounted();
  const {
    cart,
    cartCount,
    loadingSession,
    cartSyncNotices,
    clearCartSyncNotices,
    mutatingCartKeys,
    updateCartItem,
    removeCartItem,
    clearCart,
  } = useStorefront();
  const [quickViewId, setQuickViewId] = useState<number | null>(null);
  const [clearDialogOpen, setClearDialogOpen] = useState(false);
  const [clearingCart, setClearingCart] = useState(false);

  async function handleConfirmClearCart() {
    if (clearingCart) return;
    setClearingCart(true);
    try {
      await clearCart();
      setClearDialogOpen(false);
    } finally {
      setClearingCart(false);
    }
  }

  const items = cart?.items ?? [];
  const totalAmount = cart?.totalAmount ?? 0;
  const shippingFee = cart?.shippingFee ?? 0;
  const remainingForFreeship = cart?.remainingForFreeship ?? 0;
  const grandTotal = totalAmount + shippingFee;

  const cartProductIds = new Set(items.map((item) => item.productId));
  const filteredUpsell = upsellProducts
    .filter((p) => p.inStock && !cartProductIds.has(p.productId))
    .slice(0, 4);

  if (!mounted || (loadingSession && !cart)) {
    return (
      <div className="mx-auto max-w-7xl px-4 py-16 sm:px-6">
        <BrandLoader label="Đang đồng bộ giỏ hàng..." />
      </div>
    );
  }

  return (
    <div className="mx-auto max-w-7xl px-4 py-10 sm:px-6 lg:py-14">
      <nav
        aria-label="Đường dẫn giỏ hàng"
        className="mb-4 flex items-center gap-2 text-xs text-[var(--sm-muted)]"
      >
        <Link href="/" className="hover:text-foreground">
          Trang chủ
        </Link>
        <span>/</span>
        <span className="font-medium text-foreground">Giỏ hàng</span>
      </nav>

      <header className="mb-8 flex flex-wrap items-end justify-between gap-4 border-b border-[var(--sm-border)] pb-6">
        <div>
          <span className="text-xs font-semibold tracking-[0.2em] text-[var(--sm-gold)] uppercase">
            SIMMEN SHOPPING BAG
          </span>
          <h1 className="font-heading mt-2 text-3xl font-semibold tracking-tight text-foreground sm:text-4xl">
            Giỏ hàng của bạn{" "}
            {cartCount > 0 ? (
              <span className="sm-tabular text-xl font-normal text-[var(--sm-muted)]">
                ({cartCount} sản phẩm)
              </span>
            ) : null}
          </h1>
        </div>

        {items.length > 0 ? (
          <Button
            type="button"
            variant="outline"
            size="sm"
            data-testid="cart-clear-trigger"
            onClick={() => setClearDialogOpen(true)}
            className="rounded-full text-xs text-[var(--sm-muted)] hover:border-[var(--sm-crimson)]/50 hover:text-[var(--sm-crimson)]"
          >
            <Trash2 className="size-3.5" />
            <span>Xóa tất cả</span>
          </Button>
        ) : null}
      </header>

      {cartSyncNotices.length > 0 ? (
        <div className="mb-6 flex items-start justify-between gap-3 rounded-2xl border border-[var(--sm-gold)]/50 bg-[var(--sm-gold-soft)] px-4 py-3 text-sm text-foreground">
          <div className="flex items-start gap-2.5">
            <AlertTriangle className="mt-0.5 size-4 shrink-0 text-[var(--sm-gold)]" />
            <ul className="space-y-1 text-xs sm:text-sm">
              {cartSyncNotices.map((notice, idx) => (
                <li key={idx}>{notice}</li>
              ))}
            </ul>
          </div>
          <button
            type="button"
            aria-label="Đóng thông báo tồn kho"
            onClick={clearCartSyncNotices}
            className="text-[var(--sm-muted)] hover:text-foreground"
          >
            <X className="size-4" />
          </button>
        </div>
      ) : null}

      {items.length === 0 ? (
        <EmptyState
          title="Giỏ hàng của bạn đang trống"
          description="Chưa có sản phẩm nào trong túi đồ. Hãy khám phá những thiết kế Polo, Sơ mi và Quần Tây may đo từ bộ sưu tập mới nhất."
          actionLabel="Khám phá bộ sưu tập"
          actionHref="/products"
        />
      ) : (
        <div className="grid gap-8 lg:grid-cols-12">
          {/* Left: Freeship + Item list */}
          <div className="space-y-5 lg:col-span-8">
            <FreeshipProgressBar
              totalAmount={totalAmount}
              totalItems={cartCount}
              freeshipThreshold={cart?.freeshipThreshold}
              remainingForFreeship={cart?.remainingForFreeship}
              freeshipPercent={cart?.freeshipPercent}
            />

            <div className="space-y-4">
              {items.map((item) => {
                const busy = mutatingCartKeys.includes(item.key);
                return (
                  <article
                    key={item.key}
                    data-testid={`cart-row-${item.key}`}
                    className="flex flex-col gap-4 rounded-2xl border border-[var(--sm-border)] bg-[var(--sm-surface)] p-4 sm:flex-row sm:items-center sm:p-5"
                  >
                    <div className="flex flex-1 items-start gap-4">
                      <Link
                        href={`/products/${item.productId}`}
                        className="relative aspect-[4/5] w-24 shrink-0 overflow-hidden rounded-xl border border-[var(--sm-border)] bg-muted"
                      >
                        <SimmenImage
                          src={item.image}
                          alt={item.productName}
                          fill
                          sizes="96px"
                          className="object-cover"
                        />
                      </Link>

                      <div className="min-w-0 flex-1 space-y-1.5">
                        <Link
                          href={`/products/${item.productId}`}
                          className="line-clamp-2 text-sm font-semibold text-foreground hover:text-[var(--sm-gold)] sm:text-base"
                        >
                          {item.productName}
                        </Link>
                        <p className="text-xs text-[var(--sm-muted)]">
                          Kích cỡ: <strong className="text-foreground">{item.size}</strong>
                          {item.colorName ? ` · Màu: ${item.colorName}` : ""}
                        </p>
                        <p className="sm-tabular text-xs text-[var(--sm-muted)]">
                          Đơn giá: {formatVnd(item.price)}
                        </p>
                        {item.stock > 0 && item.stock <= 5 ? (
                          <p className="text-[11px] font-medium text-[var(--sm-gold)]">
                            Chỉ còn {item.stock} sản phẩm trong kho
                          </p>
                        ) : null}
                      </div>
                    </div>

                    <div className="flex items-center justify-between gap-4 border-t border-[var(--sm-border)] pt-3 sm:border-t-0 sm:pt-0">
                      <div className="inline-flex items-center rounded-full border border-[var(--sm-border)] bg-background">
                        <button
                          type="button"
                          disabled={busy || item.quantity <= 1}
                          onClick={() =>
                            void updateCartItem(item.key, item.quantity - 1)
                          }
                          aria-label={`Giảm số lượng ${item.productName}`}
                          className="inline-flex size-8 items-center justify-center text-foreground disabled:opacity-40"
                        >
                          <Minus className="size-3.5" />
                        </button>
                        <span
                          data-testid={`cart-qty-${item.key}`}
                          className="sm-tabular min-w-8 text-center text-xs font-semibold"
                        >
                          {item.quantity}
                        </span>
                        <button
                          type="button"
                          disabled={busy || item.quantity >= item.stock}
                          onClick={() =>
                            void updateCartItem(item.key, item.quantity + 1)
                          }
                          aria-label={`Tăng số lượng ${item.productName}`}
                          className="inline-flex size-8 items-center justify-center text-foreground disabled:opacity-40"
                        >
                          <Plus className="size-3.5" />
                        </button>
                      </div>

                      <div className="flex items-center gap-3">
                        <span className="sm-price min-w-24 text-right text-sm font-bold sm:text-base">
                          {formatVnd(item.subTotal)}
                        </span>
                        <button
                          type="button"
                          disabled={busy}
                          onClick={() => void removeCartItem(item.key)}
                          aria-label={`Xóa ${item.productName}`}
                          className="rounded-full p-1.5 text-[var(--sm-muted)] transition-colors hover:bg-muted hover:text-[var(--sm-crimson)] disabled:opacity-40"
                        >
                          <Trash2 className="size-4" />
                        </button>
                      </div>
                    </div>
                  </article>
                );
              })}
            </div>
          </div>

          {/* Right: Summary card */}
          <aside className="lg:col-span-4">
            <div className="sticky top-24 space-y-5 rounded-2xl border border-[var(--sm-border)] bg-[var(--sm-surface)] p-6">
              <h2 className="font-heading text-xl font-semibold text-foreground">
                Tóm tắt đơn hàng
              </h2>

              <div className="space-y-3 border-y border-[var(--sm-border)] py-4 text-sm">
                <div className="flex items-center justify-between text-[var(--sm-muted)]">
                  <span>Tạm tính ({cartCount} sản phẩm)</span>
                  <span className="sm-tabular font-medium text-foreground">
                    {formatVnd(totalAmount)}
                  </span>
                </div>
                <div className="flex items-center justify-between text-[var(--sm-muted)]">
                  <span>Phí giao hàng dự kiến</span>
                  <span
                    data-testid="cart-shipping-fee"
                    className={
                      shippingFee === 0
                        ? "font-semibold text-emerald-600 dark:text-emerald-400"
                        : "sm-tabular font-medium text-foreground"
                    }
                  >
                    {shippingFee === 0 ? "Miễn phí" : formatVnd(shippingFee)}
                  </span>
                </div>
                <p className="text-xs text-[var(--sm-muted)]">
                  Mã giảm giá Voucher &amp; điểm Loyalty được áp dụng ở bước
                  thanh toán tiếp theo.
                </p>
              </div>

              <div className="flex items-center justify-between">
                <span className="text-sm font-semibold text-foreground">
                  Tổng dự kiến
                </span>
                <span className="sm-price text-xl font-bold">
                  {formatVnd(grandTotal)}
                </span>
              </div>

              <div className="space-y-2.5">
                <SheenLink href="/checkout" className="h-11 w-full">
                  <span>Tiến hành thanh toán</span>
                  <ChevronRight className="size-4" strokeWidth={1.6} />
                </SheenLink>

                <Link
                  href="/products"
                  className="inline-flex h-10 w-full items-center justify-center rounded-full border border-[var(--sm-border)] text-xs font-medium text-foreground transition-colors hover:border-[var(--sm-gold)]"
                >
                  Tiếp tục mua sắm
                </Link>
              </div>

              <ul className="space-y-2 border-t border-[var(--sm-border)] pt-4 text-xs text-[var(--sm-muted)]">
                <li className="flex items-center gap-2">
                  <RefreshCw className="size-3.5 text-[var(--sm-gold)]" />
                  <span>Đổi size hoặc mẫu miễn phí trong 30 ngày</span>
                </li>
                <li className="flex items-center gap-2">
                  <ShieldCheck className="size-3.5 text-[var(--sm-gold)]" />
                  <span>Kiểm tra hàng nguyên vẹn trước khi thanh toán</span>
                </li>
                <li className="flex items-center gap-2">
                  <Gift className="size-3.5 text-[var(--sm-gold)]" />
                  <span>Hộp đóng gói chỉn chu chuẩn quà tặng SIMMEN</span>
                </li>
              </ul>
            </div>
          </aside>
        </div>
      )}

      {/* Upsell to unlock freeship */}
      {items.length > 0 &&
      remainingForFreeship > 0 &&
      filteredUpsell.length > 0 ? (
        <section
          data-testid="freeship-upsell"
          className="mt-14 border-t border-[var(--sm-border)] pt-10"
        >
          <div className="mb-6 flex flex-col justify-between gap-2 sm:flex-row sm:items-end">
            <div>
              <span className="text-xs font-semibold tracking-[0.2em] text-[var(--sm-gold)] uppercase">
                ĐẠT FREESHIP 500.000₫
              </span>
              <h2 className="font-heading mt-1 text-2xl font-semibold text-foreground">
                Gợi ý phối kèm để miễn phí giao hàng
              </h2>
            </div>
            <Link
              href="/products"
              className="group inline-flex items-center gap-1 text-xs font-medium text-[var(--sm-muted)] underline-offset-4 hover:text-[var(--sm-gold)] hover:underline"
            >
              <span>Xem thêm thiết kế</span>
              <ChevronRight
                className="size-3.5 transition-transform group-hover:translate-x-0.5"
                strokeWidth={1.6}
                aria-hidden="true"
              />
            </Link>
          </div>

          <div className="grid grid-cols-2 gap-x-4 gap-y-8 sm:gap-x-6 lg:grid-cols-4">
            {filteredUpsell.map((product) => (
              <ProductCard
                key={product.productId}
                product={product}
                onQuickView={(pid) => setQuickViewId(pid)}
              />
            ))}
          </div>
        </section>
      ) : null}

      <RecentlyViewedStrip />

      <ProductQuickViewDialog
        productId={quickViewId}
        open={quickViewId !== null}
        onOpenChange={(open) => {
          if (!open) setQuickViewId(null);
        }}
      />

      <Dialog open={clearDialogOpen} onOpenChange={setClearDialogOpen}>
        <DialogContent className="sm:max-w-md">
          <DialogHeader>
            <DialogTitle className="font-heading text-xl">
              Xóa toàn bộ giỏ hàng?
            </DialogTitle>
            <DialogDescription>
              Thao tác này sẽ gỡ bỏ toàn bộ {cartCount} sản phẩm hiện có trong
              giỏ hàng của bạn.
            </DialogDescription>
          </DialogHeader>
          <DialogFooter className="gap-2 sm:justify-end">
            <Button
              type="button"
              variant="outline"
              disabled={clearingCart}
              onClick={() => setClearDialogOpen(false)}
              className="rounded-full"
            >
              Hủy
            </Button>
            <Button
              type="button"
              variant="destructive"
              disabled={clearingCart}
              data-testid="cart-clear-confirm"
              onClick={() => void handleConfirmClearCart()}
              className="rounded-full"
            >
              {clearingCart ? "Đang xóa..." : "Xóa tất cả"}
            </Button>
          </DialogFooter>
        </DialogContent>
      </Dialog>
    </div>
  );
}
