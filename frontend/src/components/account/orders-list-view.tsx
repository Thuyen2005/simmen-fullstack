"use client";

import { useEffect, useState } from "react";
import Link from "next/link";
import { useRouter, useSearchParams } from "next/navigation";
import { ChevronLeft, ChevronRight, CreditCard, Package } from "lucide-react";
import { Button } from "@/components/ui/button";
import { EmptyState } from "@/components/shared/empty-state";
import { useStorefront } from "@/components/providers/storefront-provider";
import { ApiClientError, apiFetch } from "@/lib/api-client";
import { formatVnd } from "@/lib/format";
import { cn } from "@/lib/utils";
import type { ApiResponse, OrderHistoryPageResponse } from "@/types/api";

const STATUS_TABS: Array<{ key: string; label: string; countKey?: string }> = [
  { key: "all", label: "Tất cả" },
  { key: "0", label: "Chờ xác nhận", countKey: "pending" },
  { key: "1", label: "Đang giao", countKey: "shipping" },
  { key: "2", label: "Hoàn tất", countKey: "completed" },
  { key: "3", label: "Đã hủy", countKey: "cancelled" },
];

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

export function OrdersListView() {
  const router = useRouter();
  const searchParams = useSearchParams();
  const { auth } = useStorefront();

  const rawStatus = searchParams.get("status");
  const statusKey =
    rawStatus && ["0", "1", "2", "3"].includes(rawStatus) ? rawStatus : "all";
  const parsedPage = Number.parseInt(searchParams.get("page") || "1", 10);
  const currentPage =
    Number.isSafeInteger(parsedPage) && parsedPage > 0 ? parsedPage : 1;

  const [retryTick, setRetryTick] = useState(0);
  const queryKey = `${statusKey}:${currentPage}:${retryTick}`;
  const [loadedKey, setLoadedKey] = useState<string>("");
  const [data, setData] = useState<OrderHistoryPageResponse | null>(null);
  const [loadError, setLoadError] = useState<string | null>(null);

  useEffect(() => {
    if (!auth?.authenticated) return;
    let active = true;

    async function fetchOrders() {
      const params = new URLSearchParams();
      if (statusKey !== "all") params.set("status", statusKey);
      params.set("page", String(currentPage));
      params.set("pageSize", "8");

      try {
        const res = await apiFetch<ApiResponse<OrderHistoryPageResponse>>(
          `/api/v1/orders?${params.toString()}`,
          { method: "GET", cache: "no-store" }
        );
        if (!active) return;
        setData(res.data);
        setLoadError(null);
        setLoadedKey(queryKey);
      } catch (err) {
        if (!active) return;
        setLoadError(
          err instanceof ApiClientError
            ? err.message
            : "Không thể tải lịch sử đơn hàng lúc này."
        );
        setLoadedKey(queryKey);
      }
    }

    void fetchOrders();
    return () => {
      active = false;
    };
  }, [auth?.authenticated, currentPage, queryKey, statusKey]);

  const loading = loadedKey !== queryKey;

  function navigateFilter(nextStatus: string, nextPage: number) {
    const params = new URLSearchParams();
    if (nextStatus !== "all") params.set("status", nextStatus);
    if (nextPage > 1) params.set("page", String(nextPage));
    const qs = params.toString();
    router.push(qs ? `/account/orders?${qs}` : "/account/orders");
  }

  return (
    <div className="space-y-6">
      <div className="rounded-3xl border border-[var(--sm-border)] bg-[var(--sm-surface)] p-6 shadow-sm">
        <p className="text-xs font-semibold tracking-[0.22em] text-[var(--sm-gold)] uppercase">
          Lịch sử mua sắm
        </p>
        <h1 className="mt-1 font-heading text-2xl font-medium text-foreground sm:text-3xl">
          Đơn hàng của tôi
        </h1>

        <div className="mt-5 flex flex-wrap gap-2">
          {STATUS_TABS.map((tab) => {
            const active = statusKey === tab.key;
            const count =
              tab.countKey && data?.statusCounts
                ? data.statusCounts[tab.countKey] ?? 0
                : null;
            return (
              <button
                key={tab.key}
                type="button"
                onClick={() => navigateFilter(tab.key, 1)}
                className={cn(
                  "inline-flex items-center gap-1.5 rounded-full border px-4 py-1.5 text-xs font-medium transition-colors",
                  active
                    ? "border-[var(--sm-gold)] bg-[var(--sm-gold)] text-[#0b0d11]"
                    : "border-[var(--sm-border)] bg-background text-foreground hover:border-[var(--sm-gold)]"
                )}
              >
                <span>{tab.label}</span>
                {count !== null ? (
                  <span className="sm-tabular opacity-80">({count})</span>
                ) : null}
              </button>
            );
          })}
        </div>
      </div>

      {loading ? (
        <div className="space-y-3">
          {[1, 2, 3].map((idx) => (
            <div
              key={idx}
              className="h-28 animate-pulse rounded-3xl bg-muted"
            />
          ))}
        </div>
      ) : loadError ? (
        <EmptyState
          title="Không thể tải lịch sử đơn hàng"
          description={loadError}
          actionLabel="Thử lại"
          onRetry={() => setRetryTick((n) => n + 1)}
        />
      ) : !data || data.page.items.length === 0 ? (
        <div className="rounded-3xl border border-[var(--sm-border)] bg-[var(--sm-surface)] p-10 text-center">
          <Package
            className="mx-auto size-10 text-[var(--sm-muted)]"
            strokeWidth={1.5}
          />
          <h2 className="mt-3 font-heading text-xl font-medium text-foreground">
            Chưa có đơn hàng nào ở trạng thái này
          </h2>
          <p className="mt-1 text-sm text-[var(--sm-muted)]">
            Khám phá các thiết kế mới nhất trong bộ sưu tập SIMMEN.
          </p>
          <Link
            href="/products"
            className="mt-5 inline-flex h-10 items-center justify-center rounded-full bg-[var(--sm-obsidian)] px-6 text-xs font-medium text-[#faf9f6] dark:bg-[var(--sm-gold)] dark:text-[#0b0d11]"
          >
            Mua sắm ngay
          </Link>
        </div>
      ) : (
        <div className="space-y-4">
          {data.page.items.map((order) => (
            <article
              key={order.orderId}
              data-testid={`order-card-${order.orderId}`}
              className="rounded-3xl border border-[var(--sm-border)] bg-[var(--sm-surface)] p-5 shadow-sm transition-colors hover:border-[var(--sm-gold)]/60"
            >
              <div className="flex flex-wrap items-start justify-between gap-3 border-b border-[var(--sm-border)] pb-3.5">
                <div>
                  <div className="flex flex-wrap items-center gap-2">
                    <span className="font-heading text-lg font-medium text-foreground">
                      Đơn hàng #{order.orderId}
                    </span>
                    <span className="rounded-full bg-muted px-2.5 py-0.5 text-[11px] font-semibold text-foreground">
                      {order.statusLabel}
                    </span>
                    <span
                      className={cn(
                        "rounded-full px-2.5 py-0.5 text-[11px] font-semibold",
                        order.paymentStatus === "PAID"
                          ? "bg-emerald-500/15 text-emerald-700 dark:text-emerald-300"
                          : "bg-[var(--sm-gold-soft)] text-[var(--sm-gold)]"
                      )}
                    >
                      {order.paymentStatusLabel}
                    </span>
                  </div>
                  <p className="mt-1 text-xs text-[var(--sm-muted)]">
                    Đặt lúc {formatOrderDate(order.orderDate)} •{" "}
                    {order.totalQuantity} sản phẩm • {order.paymentMethod}
                  </p>
                </div>

                <div className="text-right">
                  <p className="text-[11px] text-[var(--sm-muted)] uppercase">
                    Tổng thanh toán
                  </p>
                  <p className="sm-price text-lg font-semibold">
                    {formatVnd(order.totalAmount)}
                  </p>
                </div>
              </div>

              <div className="mt-3.5 flex flex-wrap items-center justify-between gap-3">
                <p className="line-clamp-1 text-xs text-[var(--sm-muted)]">
                  Giao tới: {order.receiverName} ({order.receiverPhone}) —{" "}
                  {order.shippingAddress}
                </p>

                <div className="flex flex-wrap items-center gap-2">
                  {order.onlinePending ? (
                    <Link
                      href={`/payment/${order.orderId}`}
                      className="inline-flex h-8 items-center gap-1.5 rounded-full bg-[var(--sm-gold)] px-3.5 text-xs font-semibold text-[#0b0d11]"
                    >
                      <CreditCard className="size-3.5" />
                      Thanh toán ngay
                    </Link>
                  ) : null}
                  <Link
                    href={`/account/orders/${order.orderId}`}
                    className="inline-flex h-8 items-center justify-center rounded-full border border-[var(--sm-border)] px-4 text-xs font-medium text-foreground transition-colors hover:border-[var(--sm-gold)] hover:text-[var(--sm-gold)]"
                  >
                    Xem chi tiết
                  </Link>
                </div>
              </div>
            </article>
          ))}

          {data.page.totalPages > 1 ? (
            <div className="flex items-center justify-between pt-2">
              <Button
                type="button"
                variant="outline"
                size="sm"
                disabled={!data.page.hasPrevious}
                onClick={() => navigateFilter(statusKey, currentPage - 1)}
                className="rounded-full"
              >
                <ChevronLeft className="size-4" />
                Trang trước
              </Button>
              <span className="sm-tabular text-xs text-[var(--sm-muted)]">
                Trang {data.page.page} / {data.page.totalPages}
              </span>
              <Button
                type="button"
                variant="outline"
                size="sm"
                disabled={!data.page.hasNext}
                onClick={() => navigateFilter(statusKey, currentPage + 1)}
                className="rounded-full"
              >
                Trang sau
                <ChevronRight className="size-4" />
              </Button>
            </div>
          ) : null}
        </div>
      )}
    </div>
  );
}
