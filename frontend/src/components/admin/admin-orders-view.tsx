"use client";

import { useCallback, useEffect, useState, type FormEvent } from "react";
import { useSearchParams } from "next/navigation";
import {
  BadgeCheck,
  CheckCircle2,
  Download,
  Eye,
  Loader2,
  Printer,
  RotateCcw,
  Search,
  ShieldCheck,
  Truck,
  XCircle,
} from "lucide-react";
import { toast } from "sonner";
import { Button } from "@/components/ui/button";
import {
  Dialog,
  DialogContent,
  DialogDescription,
  DialogFooter,
  DialogHeader,
  DialogTitle,
} from "@/components/ui/dialog";
import { Input } from "@/components/ui/input";
import {
  Sheet,
  SheetContent,
  SheetDescription,
  SheetHeader,
  SheetTitle,
} from "@/components/ui/sheet";
import { useStorefront } from "@/components/providers/storefront-provider";
import { EmptyState } from "@/components/shared/empty-state";
import { PrintInvoiceHeader } from "@/components/shared/print-invoice-header";
import { SimmenImage } from "@/components/shared/simmen-image";
import { ApiClientError, apiFetch } from "@/lib/api-client";
import { formatVnd } from "@/lib/format";
import { useMounted } from "@/lib/use-mounted";
import { cn } from "@/lib/utils";
import type {
  AdminOrderDetailDto,
  AdminOrderStatusResponse,
  AdminOrderSummaryDto,
} from "@/types/admin";
import type { ApiResponse, PageResponse } from "@/types/api";

const STATUS_TABS: { value: string; label: string }[] = [
  { value: "", label: "Tất cả" },
  { value: "0", label: "Chờ xác nhận" },
  { value: "1", label: "Đang giao" },
  { value: "2", label: "Hoàn tất" },
  { value: "3", label: "Đã hủy" },
];

function formatDateTime(raw: string | null | undefined): string {
  if (!raw) return "—";
  const dt = new Date(raw);
  if (Number.isNaN(dt.getTime())) return raw;
  return new Intl.DateTimeFormat("vi-VN", {
    day: "2-digit",
    month: "2-digit",
    year: "numeric",
    hour: "2-digit",
    minute: "2-digit",
  }).format(dt);
}

function paymentStatusBadgeClass(paymentStatus: string): string {
  switch ((paymentStatus || "").toUpperCase()) {
    case "PAID":
      return "bg-emerald-500/10 text-emerald-600 dark:text-emerald-400";
    case "PENDING":
      return "bg-[var(--sm-gold-soft)] text-[var(--sm-gold)]";
    case "EXPIRED":
    case "CANCELLED":
    case "FAILED":
      return "bg-destructive/10 text-[var(--sm-crimson)]";
    default:
      return "bg-muted text-[var(--sm-muted)]";
  }
}

function statusBadgeClass(status: number): string {
  switch (status) {
    case 0:
      return "bg-[var(--sm-gold-soft)] text-[var(--sm-gold)]";
    case 1:
      return "bg-sky-500/10 text-sky-600 dark:text-sky-400";
    case 2:
      return "bg-emerald-500/10 text-emerald-600 dark:text-emerald-400";
    case 3:
    default:
      return "bg-destructive/10 text-[var(--sm-crimson)]";
  }
}

function statusActionMeta(nextStatus: number): {
  label: string;
  variant: "default" | "outline" | "destructive";
  icon: typeof Truck;
} {
  switch (nextStatus) {
    case 1:
      return {
        label: "Chuyển Đang giao",
        variant: "default",
        icon: Truck,
      };
    case 2:
      return {
        label: "Hoàn tất đơn",
        variant: "default",
        icon: CheckCircle2,
      };
    case 3:
    default:
      return {
        label: "Hủy & Hoàn kho",
        variant: "destructive",
        icon: XCircle,
      };
  }
}

export function AdminOrdersView() {
  const mounted = useMounted();
  const searchParams = useSearchParams();
  const { auth } = useStorefront();
  const isAdmin =
    mounted && Boolean(auth?.authenticated && auth.user?.roleName === "ADMIN");

  const initialOrderId = searchParams.get("orderId");

  const [statusFilter, setStatusFilter] = useState("");
  const [keyword, setKeyword] = useState("");
  const [submittedQ, setSubmittedQ] = useState("");
  const [page, setPage] = useState(1);

  const [orderPage, setOrderPage] =
    useState<PageResponse<AdminOrderSummaryDto> | null>(null);
  const [loadError, setLoadError] = useState<string | null>(null);
  const [loadedKey, setLoadedKey] = useState("");

  const [selectedOrderId, setSelectedOrderId] = useState<number | null>(() =>
    initialOrderId && /^\d+$/.test(initialOrderId)
      ? Number.parseInt(initialOrderId, 10)
      : null
  );
  const [detail, setDetail] = useState<AdminOrderDetailDto | null>(null);
  const [detailLoadingId, setDetailLoadingId] = useState<number | null>(null);
  const [detailError, setDetailError] = useState<string | null>(null);
  const [detailRetryTick, setDetailRetryTick] = useState(0);
  const [updatingStatus, setUpdatingStatus] = useState(false);
  const [cancelConfirmOpen, setCancelConfirmOpen] = useState(false);
  const [confirmPaymentOpen, setConfirmPaymentOpen] = useState(false);
  const [confirmingPayment, setConfirmingPayment] = useState(false);
  const [paymentRefInput, setPaymentRefInput] = useState("");
  const [paymentNoteInput, setPaymentNoteInput] = useState("");

  const activeDetail =
    detail && detail.orderId === selectedOrderId ? detail : null;

  const queryKey = `${statusFilter}:${submittedQ}:${page}`;
  const loading = isAdmin && loadedKey !== queryKey;
  const hasFilters = Boolean(statusFilter || submittedQ);

  const reloadOrders = useCallback(async () => {
    const params = new URLSearchParams();
    if (statusFilter) params.set("status", statusFilter);
    if (submittedQ) params.set("q", submittedQ);
    params.set("page", String(page));
    params.set("pageSize", "10");

    setLoadError(null);
    try {
      const res = await apiFetch<
        ApiResponse<PageResponse<AdminOrderSummaryDto>>
      >(`/api/v1/admin/orders?${params.toString()}`, {
        method: "GET",
        cache: "no-store",
      });
      setOrderPage(res.data);
    } catch (err) {
      const msg =
        err instanceof ApiClientError
          ? err.message
          : "Không thể tải danh sách đơn hàng.";
      setLoadError(msg);
      toast.error(msg);
    } finally {
      setLoadedKey(queryKey);
    }
  }, [statusFilter, submittedQ, page, queryKey]);

  useEffect(() => {
    if (!isAdmin) return;
    let active = true;
    const params = new URLSearchParams();
    if (statusFilter) params.set("status", statusFilter);
    if (submittedQ) params.set("q", submittedQ);
    params.set("page", String(page));
    params.set("pageSize", "10");

    async function load() {
      setLoadError(null);
      try {
        const res = await apiFetch<
          ApiResponse<PageResponse<AdminOrderSummaryDto>>
        >(`/api/v1/admin/orders?${params.toString()}`, {
          method: "GET",
          cache: "no-store",
        });
        if (!active) return;
        setOrderPage(res.data);
      } catch (err) {
        if (!active) return;
        const msg =
          err instanceof ApiClientError
            ? err.message
            : "Không thể tải danh sách đơn hàng.";
        setLoadError(msg);
        toast.error(msg);
      } finally {
        if (active) setLoadedKey(queryKey);
      }
    }
    void load();
    return () => {
      active = false;
    };
  }, [isAdmin, statusFilter, submittedQ, page, queryKey]);

  useEffect(() => {
    if (!isAdmin || selectedOrderId === null) return;
    let active = true;

    async function loadDetail() {
      setDetailError(null);
      setDetailLoadingId(selectedOrderId);
      try {
        const res = await apiFetch<ApiResponse<AdminOrderDetailDto>>(
          `/api/v1/admin/orders/${selectedOrderId}`,
          { method: "GET", cache: "no-store" }
        );
        if (!active) return;
        setDetail(res.data);
      } catch (err) {
        if (!active) return;
        const msg =
          err instanceof ApiClientError
            ? err.message
            : "Không thể tải chi tiết đơn hàng.";
        setDetailError(msg);
        toast.error(msg);
      } finally {
        if (active) setDetailLoadingId(null);
      }
    }
    void loadDetail();
    return () => {
      active = false;
    };
  }, [isAdmin, selectedOrderId, detailRetryTick]);

  function handleSearch(e: FormEvent<HTMLFormElement>) {
    e.preventDefault();
    setSubmittedQ(keyword.trim());
    setPage(1);
  }

  function resetFilters() {
    setStatusFilter("");
    setKeyword("");
    setSubmittedQ("");
    setPage(1);
  }

  async function handleUpdateStatus(nextStatus: number) {
    if (!activeDetail || updatingStatus) return;
    setUpdatingStatus(true);
    try {
      const res = await apiFetch<ApiResponse<AdminOrderStatusResponse>>(
        `/api/v1/admin/orders/${activeDetail.orderId}/status`,
        {
          method: "PATCH",
          headers: { "Content-Type": "application/json" },
          body: JSON.stringify({ status: nextStatus }),
        }
      );
      setDetail(res.data.order);
      if (res.data.unpaidOnlineWarning) {
        toast.warning(res.message);
      } else {
        toast.success(res.message || "Đã cập nhật trạng thái đơn hàng.");
      }
      setCancelConfirmOpen(false);
      await reloadOrders();
    } catch (err) {
      toast.error(
        err instanceof ApiClientError
          ? err.message
          : "Không thể cập nhật trạng thái đơn hàng."
      );
    } finally {
      setUpdatingStatus(false);
    }
  }

  async function handleConfirmManualPayment(e: FormEvent<HTMLFormElement>) {
    e.preventDefault();
    if (!activeDetail || confirmingPayment) return;
    setConfirmingPayment(true);
    try {
      const res = await apiFetch<ApiResponse<AdminOrderDetailDto>>(
        `/api/v1/admin/orders/${activeDetail.orderId}/confirm-payment`,
        {
          method: "POST",
          headers: { "Content-Type": "application/json" },
          body: JSON.stringify({
            referenceNo: paymentRefInput.trim() || null,
            note: paymentNoteInput.trim() || null,
          }),
        }
      );
      setDetail(res.data);
      setConfirmPaymentOpen(false);
      setPaymentRefInput("");
      setPaymentNoteInput("");
      toast.success(
        res.message ||
          `Đã xác nhận thanh toán cho đơn hàng #${activeDetail.orderId}.`
      );
      await reloadOrders();
    } catch (err) {
      toast.error(
        err instanceof ApiClientError
          ? err.message
          : "Không thể xác nhận thanh toán cho đơn hàng này."
      );
    } finally {
      setConfirmingPayment(false);
    }
  }

  const csvParams = new URLSearchParams();
  if (statusFilter) csvParams.set("status", statusFilter);
  if (submittedQ) csvParams.set("q", submittedQ);
  const csvQuery = csvParams.toString();
  const csvUrl = `/api/v1/admin/orders/export.csv${
    csvQuery ? `?${csvQuery}` : ""
  }`;

  return (
    <>
      <div data-no-print="true" className="space-y-6">
        <div className="flex flex-wrap items-end justify-between gap-4 rounded-3xl border border-[var(--sm-border)] bg-[var(--sm-surface)] p-6 shadow-sm">
          <div>
            <p className="text-xs font-semibold tracking-[0.22em] text-[var(--sm-gold)] uppercase">
              Order Fulfillment
            </p>
            <h1 className="mt-1 font-heading text-2xl font-medium text-foreground">
              Quản lý Đơn hàng &amp; Giao vận
            </h1>
            <p className="mt-1 text-sm text-[var(--sm-muted)]">
              {orderPage ? `${orderPage.totalItems} đơn hàng` : "Đang tải..."}
            </p>
          </div>

          <a
            href={csvUrl}
            download
            data-testid="admin-orders-export-csv"
            className="inline-flex h-9 items-center gap-2 rounded-full border border-[var(--sm-border)] bg-background px-4 text-xs font-medium text-foreground transition-colors hover:border-[var(--sm-gold)] hover:text-[var(--sm-gold)]"
          >
            <Download className="size-3.5" />
            Xuất CSV
          </a>
        </div>

        {/* Filters */}
        <div className="space-y-3 rounded-3xl border border-[var(--sm-border)] bg-[var(--sm-surface)] p-4 shadow-sm">
          <div className="flex flex-wrap items-center gap-2">
            {STATUS_TABS.map((tab) => {
              const active = statusFilter === tab.value;
              return (
                <button
                  key={tab.value || "all"}
                  type="button"
                  data-testid={`admin-orders-tab-${tab.value || "all"}`}
                  onClick={() => {
                    setStatusFilter(tab.value);
                    setPage(1);
                  }}
                  className={cn(
                    "inline-flex h-8 items-center rounded-full border px-3.5 text-xs font-medium transition-colors",
                    active
                      ? "border-[var(--sm-gold)] bg-[var(--sm-gold-soft)] text-[var(--sm-gold)]"
                      : "border-[var(--sm-border)] bg-background text-[var(--sm-muted)] hover:border-[var(--sm-gold)] hover:text-foreground"
                  )}
                >
                  {tab.label}
                </button>
              );
            })}
          </div>

          <div className="flex flex-wrap items-center gap-2">
            <form onSubmit={handleSearch} className="flex min-w-0 flex-1 gap-2">
              <div className="relative min-w-0 flex-1">
                <Search className="pointer-events-none absolute top-1/2 left-3 size-4 -translate-y-1/2 text-[var(--sm-muted)]" />
                <Input
                  value={keyword}
                  onChange={(e) => setKeyword(e.target.value)}
                  placeholder="Tìm mã đơn, tên người nhận, số điện thoại..."
                  className="pl-9"
                />
              </div>
              <Button type="submit" variant="outline">
                Tìm
              </Button>
            </form>

            {hasFilters ? (
              <Button
                type="button"
                variant="ghost"
                size="sm"
                onClick={resetFilters}
                className="h-9 rounded-full text-xs text-[var(--sm-muted)]"
              >
                <RotateCcw className="size-3.5" />
                Đặt lại
              </Button>
            ) : null}
          </div>
        </div>

        {/* Orders Table */}
        <div className="overflow-hidden rounded-3xl border border-[var(--sm-border)] bg-[var(--sm-surface)] shadow-sm">
          {loading && !orderPage ? (
            <div className="space-y-3 p-6">
              {[1, 2, 3, 4, 5].map((i) => (
                <div
                  key={i}
                  className="h-14 animate-pulse rounded-2xl bg-muted"
                />
              ))}
            </div>
          ) : loadError && !orderPage ? (
            <div className="p-8">
              <EmptyState
                title="Không thể tải danh sách đơn hàng"
                description={loadError}
                actionLabel="Thử lại"
                onRetry={() => void reloadOrders()}
              />
            </div>
          ) : orderPage && orderPage.items.length === 0 ? (
            <div className="p-8">
              <EmptyState
                title="Chưa có đơn hàng phù hợp"
                description={
                  hasFilters
                    ? "Không tìm thấy đơn hàng nào khớp bộ lọc hiện tại."
                    : "Chưa phát sinh đơn hàng nào trong hệ thống."
                }
                actionLabel={hasFilters ? "Xóa bộ lọc" : "Tải lại"}
                onRetry={() => {
                  if (hasFilters) {
                    resetFilters();
                  } else {
                    void reloadOrders();
                  }
                }}
              />
            </div>
          ) : (
            <div className={cn("overflow-x-auto", loading && "opacity-60")}>
              <table className="w-full min-w-[760px] text-left text-sm">
                <thead>
                  <tr className="border-b border-[var(--sm-border)] text-xs text-[var(--sm-muted)]">
                    <th className="px-5 py-3.5 font-medium">Mã đơn</th>
                    <th className="px-4 py-3.5 font-medium">Người nhận</th>
                    <th className="px-4 py-3.5 font-medium">Ngày đặt</th>
                    <th className="px-4 py-3.5 font-medium">Thanh toán</th>
                    <th className="px-4 py-3.5 font-medium">Trạng thái</th>
                    <th className="px-4 py-3.5 text-right font-medium">
                      Tổng tiền
                    </th>
                    <th className="px-5 py-3.5 text-right font-medium">
                      Thao tác
                    </th>
                  </tr>
                </thead>
                <tbody className="divide-y divide-[var(--sm-border)]">
                  {orderPage?.items.map((o) => (
                    <tr
                      key={o.orderId}
                      className="transition-colors hover:bg-muted/40"
                    >
                      <td className="px-5 py-3.5 font-semibold text-foreground">
                        <span className="sm-tabular text-[var(--sm-gold)]">
                          #{o.orderId}
                        </span>
                        <span className="block text-xs font-normal text-[var(--sm-muted)]">
                          {o.totalQuantity} sản phẩm
                        </span>
                      </td>
                      <td className="px-4 py-3.5">
                        <p className="font-medium text-foreground">
                          {o.receiverName}
                        </p>
                        <p className="sm-tabular text-xs text-[var(--sm-muted)]">
                          {o.receiverPhone}
                        </p>
                      </td>
                      <td className="px-4 py-3.5 text-xs text-[var(--sm-muted)]">
                        {formatDateTime(o.orderDate)}
                      </td>
                      <td className="px-4 py-3.5 text-xs">
                        <span className="font-medium text-foreground">
                          {o.paymentMethod}
                        </span>
                        <span className="block text-[11px] text-[var(--sm-muted)]">
                          {o.paymentStatusLabel}
                        </span>
                      </td>
                      <td className="px-4 py-3.5">
                        <span
                          className={cn(
                            "inline-flex rounded-full px-2.5 py-0.5 text-[11px] font-medium",
                            statusBadgeClass(o.status)
                          )}
                        >
                          {o.statusLabel}
                        </span>
                      </td>
                      <td className="sm-price px-4 py-3.5 text-right font-semibold">
                        {formatVnd(o.totalAmount)}
                      </td>
                      <td className="px-5 py-3.5 text-right">
                        <Button
                          type="button"
                          variant="outline"
                          size="sm"
                          data-testid={`admin-view-order-${o.orderId}`}
                          onClick={() => setSelectedOrderId(o.orderId)}
                          className="h-8 rounded-full px-3 text-xs"
                        >
                          <Eye className="size-3.5" />
                          Chi tiết
                        </Button>
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          )}
        </div>

        {orderPage && orderPage.totalPages > 1 ? (
          <div className="flex items-center justify-end gap-2">
            <Button
              type="button"
              variant="outline"
              size="sm"
              disabled={!orderPage.hasPrevious}
              onClick={() => setPage((p) => Math.max(1, p - 1))}
              className="rounded-full"
            >
              Trước
            </Button>
            <span className="sm-tabular text-xs text-[var(--sm-muted)]">
              Trang {orderPage.page} / {orderPage.totalPages}
            </span>
            <Button
              type="button"
              variant="outline"
              size="sm"
              disabled={!orderPage.hasNext}
              onClick={() => setPage((p) => p + 1)}
              className="rounded-full"
            >
              Sau
            </Button>
          </div>
        ) : null}
      </div>

      {/* Order Detail Drawer */}
      <Sheet
        open={selectedOrderId !== null}
        onOpenChange={(open) => {
          if (!open) {
            setSelectedOrderId(null);
            setDetail(null);
            setDetailError(null);
            setConfirmPaymentOpen(false);
            setPaymentRefInput("");
            setPaymentNoteInput("");
          }
        }}
      >
        <SheetContent
          side="right"
          className="w-full overflow-y-auto p-0 sm:max-w-2xl print:hidden"
        >
          <SheetHeader className="border-b border-[var(--sm-border)] py-5 pr-12 pl-6">
            <div className="flex flex-wrap items-center justify-between gap-2 pr-6">
              <div>
                <SheetTitle className="font-heading text-xl">
                  Chi tiết Đơn hàng #{selectedOrderId}
                </SheetTitle>
                <SheetDescription>
                  {activeDetail
                    ? `Đặt lúc ${formatDateTime(activeDetail.orderDate)} • ${activeDetail.paymentMethod} (${activeDetail.paymentStatusLabel})`
                    : "Đang tải thông tin vận đơn..."}
                </SheetDescription>
              </div>
              {activeDetail ? (
                <span
                  className={cn(
                    "inline-flex rounded-full px-3 py-1 text-xs font-semibold",
                    statusBadgeClass(activeDetail.status)
                  )}
                >
                  {activeDetail.statusLabel}
                </span>
              ) : null}
            </div>
          </SheetHeader>

          <div className="space-y-6 p-6">
            {detailLoadingId === selectedOrderId && !activeDetail ? (
              <div className="space-y-4">
                <div className="h-24 animate-pulse rounded-2xl bg-muted" />
                <div className="h-44 animate-pulse rounded-2xl bg-muted" />
              </div>
            ) : detailError && !activeDetail ? (
              <EmptyState
                title="Không thể tải đơn hàng"
                description={detailError}
                actionLabel="Thử lại"
                onRetry={() => setDetailRetryTick((t) => t + 1)}
              />
            ) : activeDetail ? (
              <>
                {/* Shipping & Customer */}
                <div className="grid gap-4 rounded-2xl border border-[var(--sm-border)] bg-background/60 p-4 sm:grid-cols-2">
                  <div>
                    <p className="text-[11px] font-semibold tracking-wider text-[var(--sm-gold)] uppercase">
                      Thông tin nhận hàng
                    </p>
                    <p className="mt-1.5 text-sm font-semibold text-foreground">
                      {activeDetail.receiverName}
                    </p>
                    <p className="sm-tabular text-xs text-[var(--sm-muted)]">
                      {activeDetail.receiverPhone}
                    </p>
                    <p className="mt-1 text-xs leading-relaxed text-foreground">
                      {activeDetail.shippingAddress}
                    </p>
                  </div>
                  <div>
                    <p className="text-[11px] font-semibold tracking-wider text-[var(--sm-gold)] uppercase">
                      Khách hàng &amp; Ghi chú
                    </p>
                    <p className="mt-1.5 text-sm font-medium text-foreground">
                      {activeDetail.customerFullName} (@{activeDetail.customerUsername})
                    </p>
                    <p className="text-xs text-[var(--sm-muted)]">
                      {activeDetail.customerEmail || "Không có email"}
                    </p>
                    <p className="mt-2 rounded-xl border border-[var(--sm-border)] bg-[var(--sm-surface)] px-3 py-2 text-xs text-[var(--sm-muted)]">
                      Ghi chú: {activeDetail.note || "Không có ghi chú"}
                    </p>
                  </div>
                </div>

                {/* Payment Reconciliation Card */}
                <div
                  data-testid="admin-payment-reconciliation"
                  className="space-y-3 rounded-2xl border border-[var(--sm-border)] bg-[var(--sm-surface)] p-4"
                >
                  <div className="flex flex-wrap items-center justify-between gap-2">
                    <div className="flex items-center gap-2">
                      <ShieldCheck className="size-4 text-[var(--sm-gold)]" />
                      <p className="text-xs font-semibold tracking-wider text-[var(--sm-gold)] uppercase">
                        Đối soát thanh toán ({activeDetail.paymentMethod})
                      </p>
                    </div>
                    <span
                      data-testid="admin-order-payment-status-badge"
                      className={cn(
                        "inline-flex rounded-full px-2.5 py-0.5 text-[11px] font-semibold",
                        paymentStatusBadgeClass(activeDetail.paymentStatus)
                      )}
                    >
                      {activeDetail.paymentStatusLabel}
                    </span>
                  </div>

                  <div className="grid gap-2 text-xs sm:grid-cols-2">
                    <div className="rounded-xl border border-[var(--sm-border)] bg-background/60 px-3 py-2">
                      <span className="text-[11px] text-[var(--sm-muted)]">
                        Mã giao dịch
                      </span>
                      <p className="mt-0.5 font-mono font-semibold text-foreground">
                        {activeDetail.paymentTxnRef || "Không có"}
                      </p>
                    </div>
                    <div className="rounded-xl border border-[var(--sm-border)] bg-background/60 px-3 py-2">
                      <span className="text-[11px] text-[var(--sm-muted)]">
                        Mã đối soát ngân hàng
                      </span>
                      <p
                        data-testid="admin-order-gateway-trans-no"
                        className="mt-0.5 font-mono font-semibold text-foreground"
                      >
                        {activeDetail.paymentGatewayTransNo || "Chưa ghi nhận"}
                      </p>
                    </div>
                  </div>

                  {activeDetail.paymentPaidAt ? (
                    <p className="text-[11px] text-emerald-600 dark:text-emerald-400">
                      Ghi nhận thanh toán lúc{" "}
                      {formatDateTime(activeDetail.paymentPaidAt)}
                    </p>
                  ) : null}

                  {activeDetail.canAdminConfirmPayment ? (
                    <div className="flex flex-wrap items-center justify-between gap-3 rounded-xl border border-[var(--sm-gold)]/35 bg-[var(--sm-gold-soft)]/35 px-3.5 py-2.5">
                      <p className="text-xs text-[var(--sm-muted)]">
                        Dùng khi khách đã chuyển khoản nhưng sai nội dung, sai số
                        tiền lẻ hoặc webhook chưa kịp đối soát.
                      </p>
                      <Button
                        type="button"
                        size="sm"
                        data-testid="admin-confirm-payment-open"
                        onClick={() => setConfirmPaymentOpen(true)}
                        className="h-8 shrink-0 rounded-full bg-[var(--sm-obsidian)] px-4 text-xs font-semibold text-[#faf9f6] hover:bg-[var(--sm-obsidian)]/90 dark:bg-[var(--sm-gold)] dark:text-[#0b0d11]"
                      >
                        <BadgeCheck className="size-3.5" />
                        Xác nhận đã nhận tiền
                      </Button>
                    </div>
                  ) : null}
                </div>

                {/* Timeline */}
                <div>
                  <p className="mb-3 text-xs font-semibold tracking-wider text-[var(--sm-gold)] uppercase">
                    Tiến trình xử lý
                  </p>
                  <div className="grid gap-2 sm:grid-cols-3">
                    {activeDetail.timeline.map((step) => (
                      <div
                        key={step.key}
                        className={cn(
                          "rounded-2xl border p-3 text-xs",
                          step.current
                            ? "border-[var(--sm-gold)] bg-[var(--sm-gold-soft)]/50"
                            : step.done
                              ? "border-emerald-500/30 bg-emerald-500/5"
                              : "border-[var(--sm-border)] opacity-60"
                        )}
                      >
                        <p className="font-semibold text-foreground">
                          {step.label}
                        </p>
                        <p className="mt-0.5 text-[11px] text-[var(--sm-muted)]">
                          {step.description}
                        </p>
                      </div>
                    ))}
                  </div>
                </div>

                {/* Items */}
                <div className="space-y-2.5">
                  <p className="text-xs font-semibold tracking-wider text-[var(--sm-gold)] uppercase">
                    Sản phẩm ({activeDetail.items.length})
                  </p>
                  {activeDetail.items.map((item) => (
                    <div
                      key={item.detailId}
                      className="flex items-center justify-between gap-3 rounded-2xl border border-[var(--sm-border)] bg-[var(--sm-surface)] p-3"
                    >
                      <div className="flex min-w-0 items-center gap-3">
                        <div className="relative size-12 shrink-0 overflow-hidden rounded-xl border border-[var(--sm-border)] bg-muted">
                          <SimmenImage
                            src={item.image}
                            alt={item.productName}
                            fill
                            sizes="48px"
                            loading="eager"
                            className="object-cover"
                          />
                        </div>
                        <div className="min-w-0">
                          <p className="truncate text-sm font-medium text-foreground">
                            {item.productName}
                          </p>
                          <p className="text-xs text-[var(--sm-muted)]">
                            {item.size ? `Size ${item.size}` : "Tiêu chuẩn"}
                            {item.colorName ? ` • ${item.colorName}` : ""}
                            {item.sku ? ` • ${item.sku}` : ""}
                          </p>
                          <p className="sm-tabular text-xs text-[var(--sm-muted)]">
                            {item.quantity} × {formatVnd(item.unitPrice)}
                          </p>
                        </div>
                      </div>
                      <span className="sm-price shrink-0 text-sm font-semibold">
                        {formatVnd(item.subTotal)}
                      </span>
                    </div>
                  ))}
                </div>

                {/* Summary */}
                <div className="space-y-1.5 rounded-2xl border border-[var(--sm-border)] bg-background/60 p-4 text-sm">
                  <div className="flex justify-between text-xs text-[var(--sm-muted)]">
                    <span>Tạm tính</span>
                    <span className="sm-tabular">
                      {formatVnd(activeDetail.subtotalAmount)}
                    </span>
                  </div>
                  <div className="flex justify-between text-xs text-[var(--sm-muted)]">
                    <span>Phí vận chuyển</span>
                    <span className="sm-tabular">
                      {formatVnd(activeDetail.shippingFee)}
                    </span>
                  </div>
                  {activeDetail.discountAmount > 0 ? (
                    <div className="flex justify-between text-xs text-emerald-600 dark:text-emerald-400">
                      <span>
                        Giảm giá{" "}
                        {activeDetail.voucherCode ? `(${activeDetail.voucherCode})` : ""}
                      </span>
                      <span className="sm-tabular">
                        -{formatVnd(activeDetail.discountAmount)}
                      </span>
                    </div>
                  ) : null}
                  <div className="flex justify-between border-t border-[var(--sm-border)] pt-2 font-semibold">
                    <span>Tổng thanh toán</span>
                    <span className="sm-price text-base">
                      {formatVnd(activeDetail.totalAmount)}
                    </span>
                  </div>
                </div>

                {/* Actions */}
                <div className="flex flex-wrap items-center justify-between gap-2 border-t border-[var(--sm-border)] pt-4">
                  <Button
                    type="button"
                    variant="outline"
                    data-testid="admin-print-packing-slip"
                    onClick={() => window.print()}
                    className="rounded-full"
                  >
                    <Printer className="size-4" />
                    In phiếu giao hàng
                  </Button>

                  <div className="flex flex-wrap items-center gap-2">
                    {activeDetail.allowedNextStatuses.map((nextStatus) => {
                      const meta = statusActionMeta(nextStatus);
                      const Icon = meta.icon;
                      return (
                        <Button
                          key={nextStatus}
                          type="button"
                          variant={meta.variant}
                          disabled={updatingStatus}
                          data-testid={`admin-order-status-${nextStatus}`}
                          onClick={() => {
                            if (nextStatus === 3) {
                              setCancelConfirmOpen(true);
                            } else {
                              void handleUpdateStatus(nextStatus);
                            }
                          }}
                          className="rounded-full"
                        >
                          {updatingStatus ? (
                            <Loader2 className="size-4 animate-spin" />
                          ) : (
                            <Icon className="size-4" />
                          )}
                          {meta.label}
                        </Button>
                      );
                    })}
                  </div>
                </div>
              </>
            ) : null}
          </div>
        </SheetContent>
      </Sheet>

      {/* Cancel Confirmation Dialog */}
      <Dialog open={cancelConfirmOpen} onOpenChange={setCancelConfirmOpen}>
        <DialogContent>
          <DialogHeader>
            <DialogTitle>
              Xác nhận hủy đơn hàng #{activeDetail?.orderId}?
            </DialogTitle>
            <DialogDescription>
              Hệ thống sẽ chuyển trạng thái sang Đã hủy và hoàn trả toàn bộ số
              lượng tồn kho của đơn hàng này.
            </DialogDescription>
          </DialogHeader>
          <DialogFooter>
            <Button
              type="button"
              variant="outline"
              onClick={() => setCancelConfirmOpen(false)}
              disabled={updatingStatus}
            >
              Giữ lại
            </Button>
            <Button
              type="button"
              variant="destructive"
              disabled={updatingStatus}
              data-testid="admin-order-cancel-confirm"
              onClick={() => void handleUpdateStatus(3)}
            >
              {updatingStatus ? (
                <Loader2 className="size-4 animate-spin" />
              ) : (
                "Xác nhận hủy & hoàn kho"
              )}
            </Button>
          </DialogFooter>
        </DialogContent>
      </Dialog>

      {/* Manual Payment Reconciliation Dialog */}
      <Dialog
        open={confirmPaymentOpen}
        onOpenChange={(open) => {
          if (!confirmingPayment) setConfirmPaymentOpen(open);
        }}
      >
        <DialogContent data-testid="admin-confirm-payment-dialog">
          <DialogHeader>
            <DialogTitle>
              Xác nhận đã nhận tiền đơn #{activeDetail?.orderId}
            </DialogTitle>
            <DialogDescription>
              Chỉ xác nhận sau khi bạn đã kiểm tra biến động số dư hoặc sao kê
              ngân hàng khớp số tiền{" "}
              <strong className="text-foreground">
                {activeDetail ? formatVnd(activeDetail.totalAmount) : ""}
              </strong>
              .
            </DialogDescription>
          </DialogHeader>

          <form onSubmit={handleConfirmManualPayment} className="space-y-4">
            <div>
              <label
                htmlFor="admin-payment-ref"
                className="mb-1.5 block text-xs font-medium text-foreground"
              >
                Mã tham chiếu giao dịch ngân hàng (tùy chọn)
              </label>
              <Input
                id="admin-payment-ref"
                data-testid="admin-payment-ref-input"
                value={paymentRefInput}
                onChange={(e) => setPaymentRefInput(e.target.value)}
                maxLength={64}
                placeholder="VD: FT26348123456789"
                className="rounded-xl font-mono text-sm"
              />
            </div>

            <div>
              <label
                htmlFor="admin-payment-note"
                className="mb-1.5 block text-xs font-medium text-foreground"
              >
                Ghi chú đối soát (tùy chọn)
              </label>
              <Input
                id="admin-payment-note"
                data-testid="admin-payment-note-input"
                value={paymentNoteInput}
                onChange={(e) => setPaymentNoteInput(e.target.value)}
                maxLength={300}
                placeholder="VD: Khách chuyển sai nội dung, đã kiểm tra sao kê MB Bank"
                className="rounded-xl text-sm"
              />
            </div>

            <DialogFooter>
              <Button
                type="button"
                variant="outline"
                disabled={confirmingPayment}
                onClick={() => setConfirmPaymentOpen(false)}
              >
                Hủy
              </Button>
              <Button
                type="submit"
                disabled={confirmingPayment}
                data-testid="admin-confirm-payment-submit"
                className="bg-[var(--sm-obsidian)] text-[#faf9f6] hover:bg-[var(--sm-obsidian)]/90 dark:bg-[var(--sm-gold)] dark:text-[#0b0d11]"
              >
                {confirmingPayment ? (
                  <>
                    <Loader2 className="size-4 animate-spin" />
                    Đang xác nhận...
                  </>
                ) : (
                  "Xác nhận Đã thanh toán"
                )}
              </Button>
            </DialogFooter>
          </form>
        </DialogContent>
      </Dialog>

      {/* Print-Only Packing Slip */}
      {activeDetail ? (
        <section
          data-print-card="true"
          className="sm-print-only mx-auto max-w-2xl rounded-2xl border p-8 text-black"
        >
          <PrintInvoiceHeader
            subtitle="Phiếu Giao Hàng Chính Thức • Quiet Luxury Menswear"
            primaryMeta={`Đơn hàng #${activeDetail.orderId} • ${formatDateTime(activeDetail.orderDate)}`}
            secondaryMeta={`${activeDetail.paymentMethod} • ${activeDetail.paymentStatusLabel}`}
          />

          <div className="my-4 grid grid-cols-2 gap-4 text-xs">
            <div>
              <p className="font-bold uppercase">Người nhận</p>
              <p className="mt-1 font-semibold">{activeDetail.receiverName}</p>
              <p>{activeDetail.receiverPhone}</p>
              <p>{activeDetail.shippingAddress}</p>
            </div>
            <div>
              <p className="font-bold uppercase">Ghi chú giao vận</p>
              <p className="mt-1">{activeDetail.note || "Không có ghi chú"}</p>
            </div>
          </div>

          <table className="w-full border-collapse text-left text-xs">
            <thead>
              <tr className="border-y">
                <th className="py-2">Sản phẩm</th>
                <th className="py-2">Phân loại</th>
                <th className="py-2 text-right">SL</th>
                <th className="py-2 text-right">Thành tiền</th>
              </tr>
            </thead>
            <tbody>
              {activeDetail.items.map((item) => (
                <tr key={item.detailId} className="border-b">
                  <td className="py-2">{item.productName}</td>
                  <td className="py-2">
                    {[item.size, item.colorName, item.sku]
                      .filter(Boolean)
                      .join(" • ") || "Tiêu chuẩn"}
                  </td>
                  <td className="py-2 text-right">{item.quantity}</td>
                  <td className="py-2 text-right">
                    {formatVnd(item.subTotal)}
                  </td>
                </tr>
              ))}
            </tbody>
          </table>

          <div className="mt-4 space-y-1 text-right text-xs">
            <p>Tạm tính: {formatVnd(activeDetail.subtotalAmount)}</p>
            <p>Phí vận chuyển: {formatVnd(activeDetail.shippingFee)}</p>
            {activeDetail.discountAmount > 0 ? (
              <p>Giảm giá: -{formatVnd(activeDetail.discountAmount)}</p>
            ) : null}
            <p className="pt-1 text-base font-bold">
              Tổng thanh toán: {formatVnd(activeDetail.totalAmount)}
            </p>
          </div>
        </section>
      ) : null}
    </>
  );
}
