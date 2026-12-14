"use client";

import { useEffect, useState } from "react";
import Link from "next/link";
import {
  AlertCircle,
  ArrowLeft,
  CheckCircle2,
  CreditCard,
  Loader2,
  MessageSquarePlus,
  Printer,
  RotateCcw,
  XCircle,
} from "lucide-react";
import { toast } from "sonner";
import { VerifiedReviewDialog } from "@/components/account/verified-review-dialog";
import { PrintInvoiceHeader } from "@/components/shared/print-invoice-header";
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
import { useStorefront } from "@/components/providers/storefront-provider";
import { ApiClientError, apiFetch } from "@/lib/api-client";
import { formatVnd } from "@/lib/format";
import { cn } from "@/lib/utils";
import type {
  ApiResponse,
  OrderDetailDto,
  ReorderResultDto,
} from "@/types/api";

function formatOrderDate(raw: string): string {
  try {
    return new Intl.DateTimeFormat("vi-VN", {
      dateStyle: "medium",
      timeStyle: "short",
    }).format(new Date(raw));
  } catch {
    return raw;
  }
}

export function OrderDetailView({ orderId }: { orderId: number }) {
  const { auth, refreshCart, setCartDrawerOpen } = useStorefront();

  const [order, setOrder] = useState<OrderDetailDto | null>(null);
  const [loadedKey, setLoadedKey] = useState("");
  const [retryTick, setRetryTick] = useState(0);
  const [errorMsg, setErrorMsg] = useState<string | null>(null);
  const [cancelDialogOpen, setCancelDialogOpen] = useState(false);
  const [cancelling, setCancelling] = useState(false);
  const [reordering, setReordering] = useState(false);
  const [reviewTarget, setReviewTarget] = useState<{
    productId: number;
    productName: string;
    productImage?: string | null;
  } | null>(null);

  const targetKey = `${orderId}:${retryTick}`;

  useEffect(() => {
    if (!auth?.authenticated) return;
    let active = true;

    async function fetchDetail() {
      try {
        const res = await apiFetch<ApiResponse<OrderDetailDto>>(
          `/api/v1/orders/${orderId}`,
          { method: "GET", cache: "no-store" }
        );
        if (!active) return;
        setOrder(res.data);
        setErrorMsg(null);
        setLoadedKey(targetKey);
      } catch (err) {
        if (!active) return;
        setErrorMsg(
          err instanceof ApiClientError
            ? err.message
            : "Không tìm thấy thông tin đơn hàng."
        );
        setLoadedKey(targetKey);
      }
    }

    void fetchDetail();
    return () => {
      active = false;
    };
  }, [auth?.authenticated, orderId, targetKey]);

  const loading = loadedKey !== targetKey;

  async function handleConfirmCancel() {
    if (cancelling) return;
    setCancelling(true);
    try {
      const res = await apiFetch<ApiResponse<OrderDetailDto>>(
        `/api/v1/orders/${orderId}/cancel`,
        { method: "POST" }
      );
      setOrder(res.data);
      setCancelDialogOpen(false);
      toast.success(res.message || `Đã hủy đơn hàng #${orderId}.`);
    } catch (err) {
      toast.error(
        err instanceof ApiClientError
          ? err.message
          : "Không thể hủy đơn hàng lúc này."
      );
    } finally {
      setCancelling(false);
    }
  }

  async function handleReorder() {
    if (reordering) return;
    setReordering(true);
    try {
      const res = await apiFetch<ApiResponse<ReorderResultDto>>(
        `/api/v1/orders/${orderId}/reorder`,
        { method: "POST" }
      );
      await refreshCart();
      if (res.data.addedItems > 0) {
        toast.success(res.data.message);
        setCartDrawerOpen(true);
      } else {
        toast.warning(res.data.message);
      }
      if (res.data.warnings && res.data.warnings.length > 0) {
        for (const w of res.data.warnings) {
          toast.info(w);
        }
      }
    } catch (err) {
      toast.error(
        err instanceof ApiClientError
          ? err.message
          : "Không thể thêm lại sản phẩm vào giỏ."
      );
    } finally {
      setReordering(false);
    }
  }

  if (loading) {
    return (
      <div className="space-y-4">
        <div className="h-44 animate-pulse rounded-3xl bg-muted" />
        <div className="h-64 animate-pulse rounded-3xl bg-muted" />
      </div>
    );
  }

  if (errorMsg || !order) {
    return (
      <div className="rounded-3xl border border-destructive/30 bg-destructive/5 p-8 text-center">
        <AlertCircle className="mx-auto size-10 text-destructive" />
        <h1 className="mt-3 font-heading text-2xl font-medium text-foreground">
          Không tìm thấy đơn hàng #{orderId}
        </h1>
        <p className="mt-1 text-sm text-[var(--sm-muted)]">{errorMsg}</p>
        <div className="mt-5 flex flex-wrap items-center justify-center gap-3">
          <Button
            type="button"
            variant="default"
            data-testid="order-detail-retry"
            onClick={() => {
              setErrorMsg(null);
              setRetryTick((t) => t + 1);
            }}
            className="h-10 rounded-full px-5 text-sm font-medium"
          >
            <RotateCcw className="size-4" />
            Thử lại
          </Button>
          <Link
            href="/account/orders"
            className="inline-flex h-10 items-center justify-center rounded-full border border-[var(--sm-border)] px-5 text-sm font-medium text-foreground transition-colors hover:border-[var(--sm-gold)]"
          >
            Quay lại danh sách đơn hàng
          </Link>
        </div>
      </div>
    );
  }

  return (
    <div className="space-y-6">
      {/* Top Action Bar */}
      <div
        data-no-print="true"
        className="flex flex-wrap items-center justify-between gap-3"
      >
        <Link
          href="/account/orders"
          className="group inline-flex items-center gap-2 text-xs font-medium tracking-wider text-[var(--sm-muted)] uppercase transition-colors hover:text-[var(--sm-gold)]"
        >
          <ArrowLeft
            className="size-3.5 transition-transform duration-200 group-hover:-translate-x-0.5"
            strokeWidth={1.6}
          />
          Danh sách đơn hàng
        </Link>

        <div className="flex flex-wrap items-center gap-2">
          {order.onlinePending && order.paymentPagePath ? (
            <Link
              href={order.paymentPagePath}
              className="inline-flex h-9 items-center gap-1.5 rounded-full bg-[var(--sm-gold)] px-4 text-xs font-semibold text-[#0b0d11] transition-opacity hover:opacity-90"
            >
              <CreditCard className="size-3.5" strokeWidth={1.6} />
              Thanh toán ngay
            </Link>
          ) : null}

          <Button
            type="button"
            variant="outline"
            size="sm"
            onClick={() => void handleReorder()}
            disabled={reordering}
            data-testid="order-reorder-btn"
            className="h-9 rounded-full px-4"
          >
            {reordering ? (
              <Loader2 className="size-3.5 animate-spin" />
            ) : (
              <RotateCcw className="size-3.5" />
            )}
            Mua lại
          </Button>

          <Button
            type="button"
            variant="outline"
            size="sm"
            onClick={() => window.print()}
            data-testid="order-print-btn"
            className="h-9 rounded-full px-4"
          >
            <Printer className="size-3.5" />
            In hóa đơn
          </Button>

          {order.cancellable ? (
            <Button
              type="button"
              variant="destructive"
              size="sm"
              onClick={() => setCancelDialogOpen(true)}
              data-testid="order-cancel-btn"
              className="h-9 rounded-full px-4"
            >
              <XCircle className="size-3.5" />
              Hủy đơn
            </Button>
          ) : null}
        </div>
      </div>

      {/* Print-only SIMMEN Invoice Letterhead */}
      <PrintInvoiceHeader
        subtitle="Hóa đơn bán lẻ & Chi tiết đơn hàng"
        primaryMeta={`Mã đơn: #${order.orderId}`}
        secondaryMeta={`Ngày đặt: ${formatOrderDate(order.orderDate)}`}
      />

      {/* Main Invoice & Timeline Card */}
      <div
        data-print-card="true"
        className="space-y-6 rounded-3xl border border-[var(--sm-border)] bg-[var(--sm-surface)] p-6 shadow-sm sm:p-8"
      >
        <div className="flex flex-wrap items-start justify-between gap-4 border-b border-[var(--sm-border)] pb-5">
          <div>
            <p className="text-xs font-semibold tracking-[0.2em] text-[var(--sm-gold)] uppercase">
              Đơn hàng #{order.orderId}
            </p>
            <h1 className="mt-1 font-heading text-2xl font-medium text-foreground">
              <span data-testid="order-status-label">{order.statusLabel}</span>
            </h1>
            <p className="mt-1 text-xs text-[var(--sm-muted)]">
              Đặt lúc {formatOrderDate(order.orderDate)} • {order.paymentMethod}{" "}
              • {order.paymentStatusLabel}
            </p>
          </div>

          <div className="text-right">
            <p className="text-xs text-[var(--sm-muted)] uppercase">Tổng cộng</p>
            <p className="sm-price text-2xl font-semibold">
              {formatVnd(order.totalAmount)}
            </p>
          </div>
        </div>

        {/* Order Status Timeline */}
        <div data-no-print="true" className="space-y-3">
          <h2 className="text-xs font-semibold tracking-wider text-[var(--sm-muted)] uppercase">
            Tiến trình xử lý đơn hàng
          </h2>
          <ol className="grid gap-3 sm:grid-cols-2 lg:grid-cols-4">
            {order.timeline.map((step) => {
              const isCancelledStep = step.key === "CANCELLED";
              return (
                <li
                  key={step.key}
                  className={cn(
                    "rounded-2xl border p-3.5",
                    isCancelledStep
                      ? "border-destructive/40 bg-destructive/10"
                      : step.current
                      ? "border-[var(--sm-gold)] bg-[var(--sm-gold-soft)]/50"
                      : step.done
                      ? "border-emerald-500/30 bg-emerald-500/5"
                      : "border-[var(--sm-border)] opacity-60"
                  )}
                >
                  <div className="flex items-center gap-2">
                    {isCancelledStep ? (
                      <XCircle className="size-4 text-destructive" />
                    ) : (
                      <CheckCircle2
                        className={cn(
                          "size-4",
                          step.done
                            ? "text-emerald-600 dark:text-emerald-400"
                            : "text-[var(--sm-muted)]"
                        )}
                      />
                    )}
                    <span className="text-xs font-semibold text-foreground">
                      {step.label}
                    </span>
                  </div>
                  <p className="mt-1.5 text-[11px] leading-relaxed text-[var(--sm-muted)]">
                    {step.description}
                  </p>
                </li>
              );
            })}
          </ol>
        </div>

        {/* Receiver Info */}
        <div className="grid gap-4 rounded-2xl border border-[var(--sm-border)] bg-background/60 p-4 text-sm sm:grid-cols-2">
          <div>
            <p className="text-xs font-semibold tracking-wider text-[var(--sm-muted)] uppercase">
              Người nhận hàng
            </p>
            <p className="mt-1 font-medium text-foreground">
              {order.receiverName}
            </p>
            <p className="text-[var(--sm-muted)]">{order.receiverPhone}</p>
          </div>
          <div>
            <p className="text-xs font-semibold tracking-wider text-[var(--sm-muted)] uppercase">
              Địa chỉ giao hàng
            </p>
            <p className="mt-1 text-foreground">{order.shippingAddress}</p>
            {order.note ? (
              <p className="mt-1 text-xs text-[var(--sm-muted)]">
                Ghi chú: {order.note}
              </p>
            ) : null}
          </div>
        </div>

        {/* Line Items */}
        <div className="divide-y divide-[var(--sm-border)] rounded-2xl border border-[var(--sm-border)]">
          {order.items.map((item) => (
            <div
              key={item.detailId}
              className="flex items-center justify-between gap-4 p-4"
            >
              <div className="flex min-w-0 items-center gap-3.5">
                <div className="relative size-14 shrink-0 overflow-hidden rounded-xl border border-[var(--sm-border)] bg-muted">
                  <SimmenImage
                    src={item.image}
                    alt={item.productName}
                    fill
                    sizes="56px"
                    loading="eager"
                    className="object-cover"
                  />
                </div>
                <div className="min-w-0">
                  <Link
                    href={`/products/${item.productId}`}
                    className="block truncate text-sm font-medium text-foreground transition-colors hover:text-[var(--sm-gold)]"
                  >
                    {item.productName}
                  </Link>
                  <p className="mt-0.5 text-xs text-[var(--sm-muted)]">
                    {item.size ? `Size ${item.size}` : ""}
                    {item.colorName ? ` • ${item.colorName}` : ""} •{" "}
                    {formatVnd(item.unitPrice)} × {item.quantity}
                  </p>
                </div>
              </div>
              <div className="flex shrink-0 items-center gap-2.5">
                {order.status === 2 ? (
                  <Button
                    type="button"
                    variant="outline"
                    size="sm"
                    data-no-print="true"
                    onClick={() =>
                      setReviewTarget({
                        productId: item.productId,
                        productName: item.productName,
                        productImage: item.image,
                      })
                    }
                    className="h-8 rounded-full px-3 text-xs"
                  >
                    <MessageSquarePlus className="size-3.5 text-[var(--sm-gold)]" />
                    Đánh giá
                  </Button>
                ) : null}
                <span className="sm-price text-sm font-semibold">
                  {formatVnd(item.subTotal)}
                </span>
              </div>
            </div>
          ))}
        </div>

        {/* Totals */}
        <div className="space-y-2 rounded-2xl border border-[var(--sm-border)] bg-background/60 p-4 text-sm">
          <div className="flex justify-between text-[var(--sm-muted)]">
            <span>Tạm tính</span>
            <span className="sm-tabular">{formatVnd(order.subtotalAmount)}</span>
          </div>
          <div className="flex justify-between text-[var(--sm-muted)]">
            <span>Phí vận chuyển</span>
            <span className="sm-tabular">
              {order.shippingFee === 0
                ? "Miễn phí"
                : formatVnd(order.shippingFee)}
            </span>
          </div>
          {order.discountAmount > 0 ? (
            <div className="flex justify-between text-emerald-600 dark:text-emerald-400">
              <span>
                Giảm giá {order.voucherCode ? `(${order.voucherCode})` : ""}
              </span>
              <span className="sm-tabular">
                -{formatVnd(order.discountAmount)}
              </span>
            </div>
          ) : null}
          <div className="flex justify-between border-t border-[var(--sm-border)] pt-2.5 text-base font-semibold text-foreground">
            <span>Thành tiền</span>
            <span className="sm-price text-lg">
              {formatVnd(order.totalAmount)}
            </span>
          </div>
        </div>
      </div>

      {/* Cancel Confirm Dialog */}
      <Dialog open={cancelDialogOpen} onOpenChange={setCancelDialogOpen}>
        <DialogContent>
          <DialogHeader>
            <DialogTitle>Xác nhận hủy đơn hàng #{order.orderId}?</DialogTitle>
            <DialogDescription>
              Đơn hàng sẽ chuyển sang trạng thái Đã hủy và tồn kho sản phẩm (cùng
              mã giảm giá nếu có) sẽ được hoàn lại ngay.
            </DialogDescription>
          </DialogHeader>
          <DialogFooter>
            <Button
              type="button"
              variant="outline"
              onClick={() => setCancelDialogOpen(false)}
              disabled={cancelling}
            >
              Giữ đơn hàng
            </Button>
            <Button
              type="button"
              variant="destructive"
              onClick={() => void handleConfirmCancel()}
              disabled={cancelling}
              data-testid="order-cancel-confirm"
            >
              {cancelling ? (
                <>
                  <Loader2 className="size-4 animate-spin" />
                  Đang hủy...
                </>
              ) : (
                "Xác nhận hủy đơn"
              )}
            </Button>
          </DialogFooter>
        </DialogContent>
      </Dialog>

      <VerifiedReviewDialog
        open={Boolean(reviewTarget)}
        onOpenChange={(nextOpen) => {
          if (!nextOpen) setReviewTarget(null);
        }}
        product={reviewTarget}
      />
    </div>
  );
}
