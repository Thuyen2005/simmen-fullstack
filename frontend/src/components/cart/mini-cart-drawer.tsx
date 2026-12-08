"use client";

import Link from "next/link";
import { AlertTriangle, Minus, Plus, ShoppingBag, Trash2, X } from "lucide-react";
import {
  Sheet,
  SheetContent,
  SheetDescription,
  SheetFooter,
  SheetHeader,
  SheetTitle,
} from "@/components/ui/sheet";
import { FreeshipProgressBar } from "@/components/cart/freeship-progress-bar";
import { SheenLink } from "@/components/motion/sheen-button";
import { useStorefront } from "@/components/providers/storefront-provider";
import { SimmenImage } from "@/components/shared/simmen-image";
import { formatVnd } from "@/lib/format";

export function MiniCartDrawer() {
  const {
    cart,
    cartCount,
    cartDrawerOpen,
    setCartDrawerOpen,
    cartSyncNotices,
    clearCartSyncNotices,
    mutatingCartKeys,
    updateCartItem,
    removeCartItem,
  } = useStorefront();

  const items = cart?.items ?? [];
  const totalAmount = cart?.totalAmount ?? 0;
  const shippingFee = cart?.shippingFee ?? 0;
  const grandTotal = totalAmount + shippingFee;

  return (
    <Sheet open={cartDrawerOpen} onOpenChange={setCartDrawerOpen}>
      <SheetContent
        side="right"
        data-testid="mini-cart-drawer"
        className="flex w-full flex-col gap-0 p-0 sm:max-w-md"
      >
        <SheetHeader className="border-b border-[var(--sm-border)] px-5 py-4">
          <SheetTitle className="font-heading flex items-center gap-2 text-lg">
            <ShoppingBag className="size-4.5 text-[var(--sm-gold)]" />
            <span>Giỏ hàng</span>
            <span className="sm-tabular rounded-full bg-[var(--sm-gold-soft)] px-2 py-0.5 text-xs font-semibold text-[var(--sm-gold)]">
              {cartCount}
            </span>
          </SheetTitle>
          <SheetDescription className="text-xs">
            Kiểm tra nhanh sản phẩm &amp; tiến độ miễn phí giao hàng.
          </SheetDescription>
        </SheetHeader>

        {/* Freeship bar */}
        <div className="border-b border-[var(--sm-border)] px-5 py-3.5">
          <FreeshipProgressBar
            totalAmount={totalAmount}
            totalItems={cartCount}
            freeshipThreshold={cart?.freeshipThreshold}
            remainingForFreeship={cart?.remainingForFreeship}
            freeshipPercent={cart?.freeshipPercent}
          />

          {cartSyncNotices.length > 0 ? (
            <div className="mt-3 flex items-start justify-between gap-2 rounded-xl border border-[var(--sm-gold)]/50 bg-[var(--sm-gold-soft)] px-3 py-2 text-xs text-foreground">
              <div className="flex items-start gap-2">
                <AlertTriangle className="mt-0.5 size-3.5 shrink-0 text-[var(--sm-gold)]" />
                <ul className="space-y-0.5">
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
                <X className="size-3.5" />
              </button>
            </div>
          ) : null}
        </div>

        {/* Items list */}
        <div className="flex-1 overflow-y-auto px-5 py-4">
          {items.length === 0 ? (
            <div className="flex h-full flex-col items-center justify-center py-12 text-center">
              <div className="mb-4 flex size-14 items-center justify-center rounded-full border border-[var(--sm-border)] bg-[var(--sm-surface)]">
                <ShoppingBag className="size-6 text-[var(--sm-gold)]" />
              </div>
              <p className="font-heading text-lg font-semibold text-foreground">
                Giỏ hàng đang trống
              </p>
              <p className="mt-1.5 max-w-xs text-xs leading-relaxed text-[var(--sm-muted)]">
                Hãy khám phá bộ sưu tập áo Polo, Sơ mi Oxford và Quần Tây may
                đo tinh giản của SIMMEN.
              </p>
              <div
                onClick={() => setCartDrawerOpen(false)}
                className="mt-5"
              >
                <SheenLink href="/products" className="px-5 py-2 text-xs">
                  Khám phá sản phẩm
                </SheenLink>
              </div>
            </div>
          ) : (
            <ul className="space-y-4">
              {items.map((item) => {
                const busy = mutatingCartKeys.includes(item.key);
                return (
                  <li
                    key={item.key}
                    data-testid={`drawer-item-${item.key}`}
                    className="flex gap-3.5 rounded-2xl border border-[var(--sm-border)] bg-[var(--sm-surface)] p-3"
                  >
                    <Link
                      href={`/products/${item.productId}`}
                      onClick={() => setCartDrawerOpen(false)}
                      className="relative aspect-[4/5] w-20 shrink-0 overflow-hidden rounded-xl border border-[var(--sm-border)] bg-muted"
                    >
                      <SimmenImage
                        src={item.image}
                        alt={item.productName}
                        fill
                        sizes="80px"
                        className="object-cover"
                      />
                    </Link>

                    <div className="flex min-w-0 flex-1 flex-col justify-between gap-2">
                      <div className="flex items-start justify-between gap-2">
                        <div className="min-w-0">
                          <Link
                            href={`/products/${item.productId}`}
                            onClick={() => setCartDrawerOpen(false)}
                            className="line-clamp-2 text-xs font-semibold leading-snug text-foreground hover:text-[var(--sm-gold)]"
                          >
                            {item.productName}
                          </Link>
                          <p className="mt-1 text-[11px] text-[var(--sm-muted)]">
                            Size <strong>{item.size}</strong>
                            {item.colorName ? ` · ${item.colorName}` : ""}
                          </p>
                        </div>
                        <button
                          type="button"
                          disabled={busy}
                          onClick={() => void removeCartItem(item.key)}
                          aria-label={`Xóa ${item.productName}`}
                          className="shrink-0 rounded-full p-1 text-[var(--sm-muted)] transition-colors hover:text-[var(--sm-crimson)] disabled:opacity-40"
                        >
                          <Trash2 className="size-3.5" />
                        </button>
                      </div>

                      <div className="flex items-center justify-between gap-2">
                        <div className="inline-flex items-center rounded-full border border-[var(--sm-border)] bg-background">
                          <button
                            type="button"
                            disabled={busy || item.quantity <= 1}
                            onClick={() =>
                              void updateCartItem(item.key, item.quantity - 1)
                            }
                            aria-label={`Giảm số lượng ${item.productName}`}
                            className="inline-flex size-7 items-center justify-center text-foreground disabled:opacity-40"
                          >
                            <Minus className="size-3" />
                          </button>
                          <span className="sm-tabular min-w-6 text-center text-xs font-semibold">
                            {item.quantity}
                          </span>
                          <button
                            type="button"
                            disabled={busy || item.quantity >= item.stock}
                            onClick={() =>
                              void updateCartItem(item.key, item.quantity + 1)
                            }
                            aria-label={`Tăng số lượng ${item.productName}`}
                            className="inline-flex size-7 items-center justify-center text-foreground disabled:opacity-40"
                          >
                            <Plus className="size-3" />
                          </button>
                        </div>

                        <span className="sm-price text-sm font-semibold">
                          {formatVnd(item.subTotal)}
                        </span>
                      </div>
                    </div>
                  </li>
                );
              })}
            </ul>
          )}
        </div>

        {/* Footer */}
        {items.length > 0 ? (
          <SheetFooter className="mt-0 border-t border-[var(--sm-border)] bg-[var(--sm-surface)] px-5 py-4">
            <div className="space-y-1.5 text-xs">
              <div className="flex items-center justify-between text-[var(--sm-muted)]">
                <span>Tạm tính</span>
                <span className="sm-tabular font-medium text-foreground">
                  {formatVnd(totalAmount)}
                </span>
              </div>
              <div className="flex items-center justify-between text-[var(--sm-muted)]">
                <span>Phí vận chuyển dự kiến</span>
                <span
                  data-testid="drawer-shipping-fee"
                  className={
                    shippingFee === 0
                      ? "font-semibold text-emerald-600 dark:text-emerald-400"
                      : "sm-tabular font-medium text-foreground"
                  }
                >
                  {shippingFee === 0 ? "Miễn phí" : formatVnd(shippingFee)}
                </span>
              </div>
              <div className="flex items-center justify-between border-t border-[var(--sm-border)] pt-2 text-sm font-semibold">
                <span>Tổng cộng</span>
                <span className="sm-price text-base font-bold">
                  {formatVnd(grandTotal)}
                </span>
              </div>
            </div>

            <div className="mt-3 grid grid-cols-2 gap-2.5">
              <Link
                href="/cart"
                onClick={() => setCartDrawerOpen(false)}
                className="inline-flex h-10 items-center justify-center rounded-full border border-[var(--sm-border)] px-3 text-xs font-medium text-foreground transition-colors hover:border-[var(--sm-gold)]"
              >
                Xem giỏ hàng
              </Link>
              <Link
                href="/checkout"
                onClick={() => setCartDrawerOpen(false)}
                className="inline-flex h-10 items-center justify-center rounded-full bg-[var(--sm-obsidian)] px-3 text-xs font-medium text-[#faf9f6] transition-colors hover:bg-[#1f2430] dark:bg-[var(--sm-gold)] dark:text-[#0b0d11] dark:hover:bg-[var(--sm-gold-light)]"
              >
                Thanh toán
              </Link>
            </div>
          </SheetFooter>
        ) : null}
      </SheetContent>
    </Sheet>
  );
}
