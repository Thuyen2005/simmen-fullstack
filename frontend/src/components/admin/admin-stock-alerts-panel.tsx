"use client";

import { useCallback, useEffect, useState } from "react";
import Link from "next/link";
import { BellRing, CheckCircle2, Loader2, MailCheck, RotateCcw } from "lucide-react";
import { toast } from "sonner";
import { Button } from "@/components/ui/button";
import { EmptyState } from "@/components/shared/empty-state";
import { SimmenImage } from "@/components/shared/simmen-image";
import { useStorefront } from "@/components/providers/storefront-provider";
import { ApiClientError, apiFetch } from "@/lib/api-client";
import { useMounted } from "@/lib/use-mounted";
import { cn } from "@/lib/utils";
import type {
  AdminStockAlertDto,
  AdminStockAlertNotifyResponse,
} from "@/types/admin";
import type { ApiResponse, PageResponse } from "@/types/api";

type AlertStatusTab = "PENDING" | "NOTIFIED" | "ALL";

interface AdminStockAlertsPanelProps {
  onEditProduct?: (productId: number) => void;
}

export function AdminStockAlertsPanel({
  onEditProduct,
}: AdminStockAlertsPanelProps = {}) {
  const mounted = useMounted();
  const { auth } = useStorefront();
  const isAdmin =
    mounted && Boolean(auth?.authenticated && auth.user?.roleName === "ADMIN");

  const [statusTab, setStatusTab] = useState<AlertStatusTab>("PENDING");
  const [refreshTick, setRefreshTick] = useState(0);
  const [pageData, setPageData] =
    useState<PageResponse<AdminStockAlertDto> | null>(null);
  const [loadedKey, setLoadedKey] = useState("");
  const [error, setError] = useState<string | null>(null);
  const [notifyingProductId, setNotifyingProductId] = useState<number | null>(
    null
  );

  const queryKey = `${statusTab}:${refreshTick}`;
  const loading = isAdmin && loadedKey !== queryKey;

  const triggerReload = useCallback(() => {
    setRefreshTick((n) => n + 1);
  }, []);

  useEffect(() => {
    if (!isAdmin) return;
    let active = true;
    const targetKey = `${statusTab}:${refreshTick}`;
    async function fetchAlerts() {
      try {
        const res = await apiFetch<ApiResponse<PageResponse<AdminStockAlertDto>>>(
          `/api/v1/admin/stock-alerts?status=${statusTab}&page=1&pageSize=8`,
          { method: "GET", cache: "no-store" }
        );
        if (active) {
          setPageData(res.data);
          setError(null);
        }
      } catch (err) {
        if (active) {
          setError(
            err instanceof ApiClientError
              ? err.message
              : "Không thể tải danh sách chờ báo có hàng."
          );
        }
      } finally {
        if (active) {
          setLoadedKey(targetKey);
        }
      }
    }
    void fetchAlerts();
    return () => {
      active = false;
    };
  }, [isAdmin, statusTab, refreshTick]);

  async function handleNotifyProduct(productId: number) {
    if (notifyingProductId !== null) return;
    setNotifyingProductId(productId);
    try {
      const res = await apiFetch<ApiResponse<AdminStockAlertNotifyResponse>>(
        `/api/v1/admin/stock-alerts/products/${productId}/notify`,
        { method: "POST" }
      );
      toast.success(res.message);
      triggerReload();
    } catch (err) {
      toast.error(
        err instanceof ApiClientError
          ? err.message
          : "Không thể gửi thông báo có hàng."
      );
    } finally {
      setNotifyingProductId(null);
    }
  }

  const items = pageData?.items ?? [];

  return (
    <section
      id="stock-alerts"
      data-testid="admin-stock-alerts-panel"
      className="scroll-mt-24 space-y-4 rounded-2xl border border-[var(--sm-border)] bg-[var(--sm-surface)] p-5"
    >
      <div className="flex flex-col gap-3 sm:flex-row sm:items-center sm:justify-between">
        <div className="flex items-start gap-3">
          <div className="flex size-10 shrink-0 items-center justify-center rounded-xl bg-[var(--sm-gold-soft)] text-[var(--sm-gold)]">
            <BellRing className="size-4" />
          </div>
          <div>
            <h2 className="font-heading text-lg font-medium text-foreground">
              Yêu cầu chờ báo có hàng
            </h2>
            <p className="text-xs text-[var(--sm-muted)]">
              Theo dõi khách hàng để lại email khi hết size và kích hoạt gửi báo
              ngay sau khi bổ sung tồn kho.
            </p>
          </div>
        </div>

        <div className="flex flex-wrap items-center gap-1.5">
          {(
            [
              { id: "PENDING", label: "Đang chờ" },
              { id: "NOTIFIED", label: "Đã báo" },
              { id: "ALL", label: "Tất cả" },
            ] as const
          ).map((tab) => (
            <button
              key={tab.id}
              type="button"
              onClick={() => setStatusTab(tab.id)}
              className={cn(
                "rounded-full px-3 py-1.5 text-xs font-medium transition-colors",
                statusTab === tab.id
                  ? "bg-foreground text-background"
                  : "border border-[var(--sm-border)] text-[var(--sm-muted)] hover:text-foreground"
              )}
            >
              {tab.label}
            </button>
          ))}
        </div>
      </div>

      {loading ? (
        <div className="flex items-center gap-2 py-6 text-xs text-[var(--sm-muted)]">
          <Loader2 className="size-4 animate-spin" />
          Đang tải danh sách đăng ký...
        </div>
      ) : error ? (
        <div className="flex flex-wrap items-center justify-between gap-3 rounded-xl border border-destructive/30 bg-destructive/10 px-4 py-3 text-xs text-destructive">
          <span>{error}</span>
          <Button
            type="button"
            variant="outline"
            size="sm"
            onClick={triggerReload}
            className="h-8 rounded-full"
          >
            <RotateCcw className="size-3.5" />
            Thử lại
          </Button>
        </div>
      ) : items.length === 0 ? (
        <EmptyState
          title="Chưa có đăng ký chờ báo có hàng"
          description="Khi khách hàng bấm Nhận thông báo trên các biến thể tạm hết hàng, yêu cầu sẽ hiển thị tại đây."
        />
      ) : (
        <div className="overflow-x-auto">
          <table className="w-full min-w-[680px] text-left text-xs">
            <thead className="border-b border-[var(--sm-border)] text-[11px] tracking-wider text-[var(--sm-muted)] uppercase">
              <tr>
                <th className="py-2.5 pr-4 font-semibold">Sản phẩm</th>
                <th className="py-2.5 pr-4 font-semibold">Phiên bản</th>
                <th className="py-2.5 pr-4 font-semibold">Email khách hàng</th>
                <th className="py-2.5 pr-4 font-semibold">Trạng thái</th>
                <th className="py-2.5 text-right font-semibold">Thao tác</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-[var(--sm-border)]">
              {items.map((alert) => {
                const isPending = alert.status === "PENDING";
                const busy = notifyingProductId === alert.productId;
                return (
                  <tr key={alert.alertId}>
                    <td className="py-3 pr-4">
                      {onEditProduct ? (
                        <button
                          type="button"
                          data-testid={`stock-alert-edit-${alert.productId}`}
                          onClick={() => onEditProduct(alert.productId)}
                          className="flex items-center gap-2.5 text-left hover:text-[var(--sm-gold)]"
                        >
                          <div className="relative size-10 shrink-0 overflow-hidden rounded-lg border border-[var(--sm-border)] bg-muted">
                            <SimmenImage
                              src={alert.productImage}
                              alt={alert.productName}
                              fill
                              sizes="40px"
                              className="object-cover"
                            />
                          </div>
                          <div className="min-w-0">
                            <p className="truncate font-medium text-foreground">
                              {alert.productName}
                            </p>
                            <p className="text-[11px] text-[var(--sm-muted)]">
                              Tồn hiện tại: {alert.productStock}
                            </p>
                          </div>
                        </button>
                      ) : (
                        <Link
                          href={`/admin/products?edit=${alert.productId}`}
                          className="flex items-center gap-2.5 hover:text-[var(--sm-gold)]"
                        >
                          <div className="relative size-10 shrink-0 overflow-hidden rounded-lg border border-[var(--sm-border)] bg-muted">
                            <SimmenImage
                              src={alert.productImage}
                              alt={alert.productName}
                              fill
                              sizes="40px"
                              className="object-cover"
                            />
                          </div>
                          <div className="min-w-0">
                            <p className="truncate font-medium text-foreground">
                              {alert.productName}
                            </p>
                            <p className="text-[11px] text-[var(--sm-muted)]">
                              Tồn hiện tại: {alert.productStock}
                            </p>
                          </div>
                        </Link>
                      )}
                    </td>
                    <td className="py-3 pr-4 text-foreground">
                      {[alert.size ? `Size ${alert.size}` : null, alert.colorName]
                        .filter(Boolean)
                        .join(" • ") || "Mọi phiên bản"}
                    </td>
                    <td className="py-3 pr-4 font-mono text-foreground">
                      {alert.email}
                    </td>
                    <td className="py-3 pr-4">
                      {isPending ? (
                        <span className="inline-flex items-center rounded-full bg-amber-500/15 px-2.5 py-0.5 text-[11px] font-medium text-amber-700 dark:text-amber-300">
                          Đang chờ hàng
                        </span>
                      ) : (
                        <span className="inline-flex items-center gap-1 rounded-full bg-emerald-500/15 px-2.5 py-0.5 text-[11px] font-medium text-emerald-700 dark:text-emerald-300">
                          <CheckCircle2 className="size-3" />
                          Đã gửi báo
                        </span>
                      )}
                    </td>
                    <td className="py-3 text-right">
                      {isPending ? (
                        <Button
                          type="button"
                          variant="outline"
                          size="sm"
                          disabled={busy}
                          data-testid={`notify-restock-${alert.productId}`}
                          onClick={() => void handleNotifyProduct(alert.productId)}
                          className="h-8 rounded-full border-[var(--sm-gold)]/60 px-3 text-xs hover:bg-[var(--sm-gold-soft)]"
                        >
                          <MailCheck className="size-3.5 text-[var(--sm-gold)]" />
                          {busy ? "Đang gửi..." : "Báo có hàng & hoàn tất"}
                        </Button>
                      ) : (
                        <span className="text-[11px] text-[var(--sm-muted)]">
                          Đã hoàn tất
                        </span>
                      )}
                    </td>
                  </tr>
                );
              })}
            </tbody>
          </table>
        </div>
      )}
    </section>
  );
}
