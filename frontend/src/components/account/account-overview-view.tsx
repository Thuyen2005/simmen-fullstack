"use client";

import { useEffect, useState } from "react";
import Link from "next/link";
import {
  ChevronRight,
  MapPin,
  Package,
  RefreshCw,
  ShieldCheck,
  Sparkles,
} from "lucide-react";
import { Button } from "@/components/ui/button";
import { useStorefront } from "@/components/providers/storefront-provider";
import { ApiClientError, apiFetch } from "@/lib/api-client";
import { formatVnd } from "@/lib/format";
import { useMounted } from "@/lib/use-mounted";
import type { ApiResponse, OrderHistoryPageResponse } from "@/types/api";

export function AccountOverviewView() {
  const mounted = useMounted();
  const { auth } = useStorefront();
  const [recentData, setRecentData] =
    useState<OrderHistoryPageResponse | null>(null);
  const [loading, setLoading] = useState(true);
  const [loadError, setLoadError] = useState<string | null>(null);
  const [refreshTick, setRefreshTick] = useState(0);

  useEffect(() => {
    if (!auth?.authenticated) return;
    let active = true;

    async function loadSummary() {
      try {
        const res = await apiFetch<ApiResponse<OrderHistoryPageResponse>>(
          "/api/v1/orders?page=1&pageSize=3",
          { method: "GET", cache: "no-store" }
        );
        if (!active) return;
        setRecentData(res.data);
        setLoadError(null);
      } catch (err) {
        if (!active) return;
        setLoadError(
          err instanceof ApiClientError
            ? err.message
            : "Không thể tải đơn hàng gần đây lúc này."
        );
      } finally {
        if (active) setLoading(false);
      }
    }

    void loadSummary();
    return () => {
      active = false;
    };
  }, [auth?.authenticated, refreshTick]);

  const user = mounted ? auth?.user : null;
  if (!user) {
    return (
      <div className="space-y-6">
        <div className="h-44 animate-pulse rounded-3xl bg-muted" />
        <div className="grid gap-4 sm:grid-cols-3">
          <div className="h-28 animate-pulse rounded-2xl bg-muted" />
          <div className="h-28 animate-pulse rounded-2xl bg-muted" />
          <div className="h-28 animate-pulse rounded-2xl bg-muted" />
        </div>
      </div>
    );
  }

  const counts = recentData?.statusCounts ?? {
    pending: 0,
    shipping: 0,
    completed: 0,
    cancelled: 0,
  };

  return (
    <div className="space-y-6">
      <div className="rounded-3xl border border-[var(--sm-border)] bg-[var(--sm-surface)] p-6 shadow-sm sm:p-8">
        <p className="text-xs font-semibold tracking-[0.22em] text-[var(--sm-gold)] uppercase">
          SIMMEN Member Hub
        </p>
        <div className="mt-2 flex flex-wrap items-end justify-between gap-4">
          <div>
            <h1 className="font-heading text-2xl font-medium text-foreground sm:text-3xl">
              Xin chào, {user.fullName}
            </h1>
            <p className="mt-1 text-sm text-[var(--sm-muted)]">
              {user.email} {user.phone ? `• ${user.phone}` : ""}
            </p>
          </div>
          <Link
            href="/account/loyalty"
            className="inline-flex items-center gap-2 rounded-full border border-[var(--sm-gold)]/40 bg-[var(--sm-gold-soft)] px-4 py-2 text-xs font-semibold text-[var(--sm-gold)] transition-opacity hover:opacity-90"
          >
            <Sparkles className="size-3.5" />
            <span>
              Hạng {user.loyaltyTier} •{" "}
              {user.loyaltyPoints.toLocaleString("vi-VN")} điểm
            </span>
          </Link>
        </div>

        <div className="mt-6 grid grid-cols-2 gap-3 sm:grid-cols-3">
          <Link
            href="/account/orders?status=0"
            className="rounded-2xl border border-[var(--sm-border)] bg-background/60 p-4 transition-colors hover:border-[var(--sm-gold)]"
          >
            <p className="text-xs text-[var(--sm-muted)]">Chờ xác nhận</p>
            <p className="sm-tabular mt-1 font-heading text-2xl font-medium text-foreground">
              {counts.pending}
            </p>
          </Link>
          <Link
            href="/account/orders?status=1"
            className="rounded-2xl border border-[var(--sm-border)] bg-background/60 p-4 transition-colors hover:border-[var(--sm-gold)]"
          >
            <p className="text-xs text-[var(--sm-muted)]">Đang giao hàng</p>
            <p className="sm-tabular mt-1 font-heading text-2xl font-medium text-foreground">
              {counts.shipping}
            </p>
          </Link>
          <Link
            href="/account/orders?status=2"
            className="col-span-2 rounded-2xl border border-[var(--sm-border)] bg-background/60 p-4 transition-colors hover:border-[var(--sm-gold)] sm:col-span-1"
          >
            <p className="text-xs text-[var(--sm-muted)]">Đơn hoàn tất</p>
            <p className="sm-tabular mt-1 font-heading text-2xl font-medium text-foreground">
              {counts.completed}
            </p>
          </Link>
        </div>
      </div>

      {/* Quick Actions */}
      <div className="grid gap-4 sm:grid-cols-3">
        <Link
          href="/account/orders"
          className="group rounded-2xl border border-[var(--sm-border)] bg-[var(--sm-surface)] p-5 transition-colors hover:border-[var(--sm-gold)]"
        >
          <Package className="size-5 text-[var(--sm-gold)]" />
          <p className="mt-3 text-sm font-semibold text-foreground">
            Quản lý đơn hàng
          </p>
          <p className="mt-1 text-xs text-[var(--sm-muted)]">
            Xem timeline, mua lại nhanh hoặc in hóa đơn VAT.
          </p>
        </Link>
        <Link
          href="/account/addresses"
          className="group rounded-2xl border border-[var(--sm-border)] bg-[var(--sm-surface)] p-5 transition-colors hover:border-[var(--sm-gold)]"
        >
          <MapPin className="size-5 text-[var(--sm-gold)]" />
          <p className="mt-3 text-sm font-semibold text-foreground">
            Sổ địa chỉ giao hàng
          </p>
          <p className="mt-1 text-xs text-[var(--sm-muted)]">
            Lưu địa chỉ mặc định để thanh toán 1 chạm.
          </p>
        </Link>
        <Link
          href="/account/profile"
          className="group rounded-2xl border border-[var(--sm-border)] bg-[var(--sm-surface)] p-5 transition-colors hover:border-[var(--sm-gold)]"
        >
          <ShieldCheck className="size-5 text-[var(--sm-gold)]" />
          <p className="mt-3 text-sm font-semibold text-foreground">
            Hồ sơ & Bảo mật
          </p>
          <p className="mt-1 text-xs text-[var(--sm-muted)]">
            Cập nhật thông tin cá nhân và đổi mật khẩu.
          </p>
        </Link>
      </div>

      {/* Recent Orders */}
      <div className="rounded-3xl border border-[var(--sm-border)] bg-[var(--sm-surface)] p-6 shadow-sm">
        <div className="mb-4 flex items-center justify-between">
          <h2 className="font-heading text-xl font-medium text-foreground">
            Đơn hàng gần đây
          </h2>
          <Link
            href="/account/orders"
            className="inline-flex items-center gap-1 text-xs font-semibold text-[var(--sm-gold)] hover:underline"
          >
            Xem tất cả
            <ChevronRight className="size-3.5" strokeWidth={1.6} />
          </Link>
        </div>

        {loading ? (
          <div className="space-y-3">
            <div className="h-16 animate-pulse rounded-2xl bg-muted" />
            <div className="h-16 animate-pulse rounded-2xl bg-muted" />
          </div>
        ) : loadError ? (
          <div
            role="alert"
            className="flex flex-wrap items-center justify-between gap-3 rounded-2xl border border-destructive/30 bg-destructive/5 p-5 text-sm"
          >
            <p className="text-[var(--sm-muted)]">{loadError}</p>
            <Button
              type="button"
              variant="outline"
              size="sm"
              className="rounded-full"
              onClick={() => {
                setLoadError(null);
                setLoading(true);
                setRefreshTick((n) => n + 1);
              }}
            >
              <RefreshCw className="size-3.5" />
              Thử lại
            </Button>
          </div>
        ) : !recentData || recentData.page.items.length === 0 ? (
          <div className="rounded-2xl border border-dashed border-[var(--sm-border)] p-8 text-center">
            <p className="text-sm text-[var(--sm-muted)]">
              Bạn chưa có đơn hàng nào tại SIMMEN.
            </p>
            <Link
              href="/products"
              className="mt-4 inline-flex h-9 items-center justify-center rounded-full bg-[var(--sm-obsidian)] px-5 text-xs font-medium text-[#faf9f6] dark:bg-[var(--sm-gold)] dark:text-[#0b0d11]"
            >
              Khám phá bộ sưu tập
            </Link>
          </div>
        ) : (
          <div className="divide-y divide-[var(--sm-border)] rounded-2xl border border-[var(--sm-border)]">
            {recentData.page.items.map((order) => (
              <Link
                key={order.orderId}
                href={`/account/orders/${order.orderId}`}
                className="flex flex-wrap items-center justify-between gap-3 p-4 transition-colors hover:bg-muted/40"
              >
                <div>
                  <p className="text-sm font-semibold text-foreground">
                    Đơn hàng #{order.orderId}{" "}
                    <span className="ml-2 rounded-full bg-muted px-2.5 py-0.5 text-[11px] font-medium text-foreground">
                      {order.statusLabel}
                    </span>
                  </p>
                  <p className="mt-0.5 text-xs text-[var(--sm-muted)]">
                    {order.totalQuantity} sản phẩm • {order.paymentMethod} •{" "}
                    {order.paymentStatusLabel}
                  </p>
                </div>
                <span className="sm-price text-sm font-semibold">
                  {formatVnd(order.totalAmount)}
                </span>
              </Link>
            ))}
          </div>
        )}
      </div>
    </div>
  );
}
