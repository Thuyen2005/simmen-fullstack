"use client";

import { useCallback, useEffect, useState, type FormEvent } from "react";
import { Edit3, Loader2, Plus, RotateCcw, Search } from "lucide-react";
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
import { useStorefront } from "@/components/providers/storefront-provider";
import { EmptyState } from "@/components/shared/empty-state";
import { ApiClientError, apiFetch } from "@/lib/api-client";
import { triggerCatalogRevalidate } from "@/lib/admin-cache";
import { formatVnd } from "@/lib/format";
import { useMounted } from "@/lib/use-mounted";
import { cn } from "@/lib/utils";
import type { AdminVoucherDto } from "@/types/admin";
import type { ApiResponse, PageResponse } from "@/types/api";

function toDateTimeLocal(raw: string | null): string {
  if (!raw) return "";
  return raw.length >= 16 ? raw.slice(0, 16) : raw;
}

function toJavaLocalDateTime(input: string): string | null {
  const trimmed = input.trim();
  if (!trimmed) return null;
  return trimmed.length === 16 ? `${trimmed}:00` : trimmed;
}

function formatExpiry(raw: string | null): string {
  if (!raw) return "Không giới hạn";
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

export function AdminVouchersView() {
  const mounted = useMounted();
  const { auth } = useStorefront();
  const isAdmin =
    mounted && Boolean(auth?.authenticated && auth.user?.roleName === "ADMIN");

  const [keyword, setKeyword] = useState("");
  const [submittedQ, setSubmittedQ] = useState("");
  const [page, setPage] = useState(1);

  const [voucherPage, setVoucherPage] =
    useState<PageResponse<AdminVoucherDto> | null>(null);
  const [loadError, setLoadError] = useState<string | null>(null);
  const [loadedKey, setLoadedKey] = useState("");

  const [formOpen, setFormOpen] = useState(false);
  const [editing, setEditing] = useState<AdminVoucherDto | null>(null);
  const [code, setCode] = useState("");
  const [discountType, setDiscountType] = useState<"PERCENT" | "FIXED">(
    "PERCENT"
  );
  const [discountValue, setDiscountValue] = useState("10");
  const [maxDiscount, setMaxDiscount] = useState("100000");
  const [minOrderAmount, setMinOrderAmount] = useState("0");
  const [usageLimit, setUsageLimit] = useState("100");
  const [expiresAt, setExpiresAt] = useState("");
  const [activeInput, setActiveInput] = useState(true);
  const [saving, setSaving] = useState(false);
  const [togglingId, setTogglingId] = useState<number | null>(null);

  const queryKey = `${submittedQ}:${page}`;
  const loading = isAdmin && loadedKey !== queryKey;

  const reload = useCallback(async () => {
    const params = new URLSearchParams();
    if (submittedQ) params.set("q", submittedQ);
    params.set("page", String(page));
    params.set("pageSize", "10");

    setLoadError(null);
    try {
      const res = await apiFetch<ApiResponse<PageResponse<AdminVoucherDto>>>(
        `/api/v1/admin/vouchers?${params.toString()}`,
        { method: "GET", cache: "no-store" }
      );
      setVoucherPage(res.data);
    } catch (err) {
      const msg =
        err instanceof ApiClientError
          ? err.message
          : "Không thể tải danh sách mã giảm giá.";
      setLoadError(msg);
      toast.error(msg);
    } finally {
      setLoadedKey(queryKey);
    }
  }, [submittedQ, page, queryKey]);

  useEffect(() => {
    if (!isAdmin) return;
    let active = true;
    const params = new URLSearchParams();
    if (submittedQ) params.set("q", submittedQ);
    params.set("page", String(page));
    params.set("pageSize", "10");

    async function load() {
      setLoadError(null);
      try {
        const res = await apiFetch<ApiResponse<PageResponse<AdminVoucherDto>>>(
          `/api/v1/admin/vouchers?${params.toString()}`,
          { method: "GET", cache: "no-store" }
        );
        if (!active) return;
        setVoucherPage(res.data);
      } catch (err) {
        if (!active) return;
        const msg =
          err instanceof ApiClientError
            ? err.message
            : "Không thể tải danh sách mã giảm giá.";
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
  }, [isAdmin, submittedQ, page, queryKey]);

  function openCreate() {
    setEditing(null);
    setCode("");
    setDiscountType("PERCENT");
    setDiscountValue("10");
    setMaxDiscount("100000");
    setMinOrderAmount("0");
    setUsageLimit("100");
    setExpiresAt("");
    setActiveInput(true);
    setFormOpen(true);
  }

  function openEdit(v: AdminVoucherDto) {
    setEditing(v);
    setCode(v.code);
    setDiscountType(v.discountType === "FIXED" ? "FIXED" : "PERCENT");
    setDiscountValue(String(v.discountValue));
    setMaxDiscount(v.maxDiscount !== null ? String(v.maxDiscount) : "");
    setMinOrderAmount(String(v.minOrderAmount ?? 0));
    setUsageLimit(String(v.usageLimit));
    setExpiresAt(toDateTimeLocal(v.expiresAt));
    setActiveInput(v.active);
    setFormOpen(true);
  }

  async function handleSave(e: FormEvent<HTMLFormElement>) {
    e.preventDefault();
    if (saving) return;
    const cleanCode = code.trim().toUpperCase();
    const numericVal = Number.parseInt(discountValue, 10) || 0;
    const numericLimit = Number.parseInt(usageLimit, 10) || 0;

    if (!cleanCode) {
      toast.error("Vui lòng nhập mã giảm giá.");
      return;
    }
    if (numericVal <= 0) {
      toast.error("Giá trị giảm phải lớn hơn 0.");
      return;
    }
    if (discountType === "PERCENT" && numericVal > 100) {
      toast.error("Phần trăm giảm giá tối đa là 100%.");
      return;
    }
    if (numericLimit <= 0) {
      toast.error("Giới hạn lượt dùng phải lớn hơn 0.");
      return;
    }

    let parsedMaxDiscount: number | null = null;
    if (discountType === "PERCENT" && maxDiscount.trim()) {
      parsedMaxDiscount = Number.parseInt(maxDiscount.trim(), 10);
      if (!Number.isFinite(parsedMaxDiscount) || parsedMaxDiscount <= 0) {
        toast.error("Giảm tối đa phải lớn hơn 0 VNĐ hoặc để trống.");
        return;
      }
    }

    let parsedMinOrder = 0;
    if (minOrderAmount.trim()) {
      parsedMinOrder = Number.parseInt(minOrderAmount.trim(), 10);
      if (!Number.isFinite(parsedMinOrder) || parsedMinOrder < 0) {
        toast.error("Đơn tối thiểu không được nhỏ hơn 0 VNĐ.");
        return;
      }
    }

    setSaving(true);
    try {
      const url = editing
        ? `/api/v1/admin/vouchers/${editing.voucherId}`
        : "/api/v1/admin/vouchers";
      const res = await apiFetch<ApiResponse<AdminVoucherDto>>(url, {
        method: editing ? "PUT" : "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({
          code: cleanCode,
          discountType,
          discountValue: numericVal,
          maxDiscount: parsedMaxDiscount,
          minOrderAmount: parsedMinOrder,
          usageLimit: numericLimit,
          expiresAt: toJavaLocalDateTime(expiresAt),
          active: activeInput,
        }),
      });
      toast.success(res.message || "Đã lưu mã giảm giá.");
      void triggerCatalogRevalidate();
      setFormOpen(false);
      await reload();
    } catch (err) {
      toast.error(
        err instanceof ApiClientError
          ? err.message
          : "Không thể lưu mã giảm giá."
      );
    } finally {
      setSaving(false);
    }
  }

  async function handleToggleActive(v: AdminVoucherDto) {
    if (togglingId !== null) return;
    setTogglingId(v.voucherId);
    try {
      const res = await apiFetch<ApiResponse<AdminVoucherDto>>(
        `/api/v1/admin/vouchers/${v.voucherId}/toggle-active`,
        { method: "PATCH" }
      );
      toast.success(res.message);
      void triggerCatalogRevalidate();
      setVoucherPage((prev) =>
        prev
          ? {
              ...prev,
              items: prev.items.map((item) =>
                item.voucherId === v.voucherId ? res.data : item
              ),
            }
          : prev
      );
    } catch (err) {
      toast.error(
        err instanceof ApiClientError
          ? err.message
          : "Không thể đổi trạng thái mã giảm giá."
      );
    } finally {
      setTogglingId(null);
    }
  }

  return (
    <div className="space-y-6">
      <div className="flex flex-wrap items-end justify-between gap-4 rounded-3xl border border-[var(--sm-border)] bg-[var(--sm-surface)] p-6 shadow-sm">
        <div>
          <p className="text-xs font-semibold tracking-[0.22em] text-[var(--sm-gold)] uppercase">
            Promotion Studio
          </p>
          <h1 className="mt-1 font-heading text-2xl font-medium text-foreground">
            Quản lý Mã giảm giá
          </h1>
          <p className="mt-1 text-sm text-[var(--sm-muted)]">
            {voucherPage ? `${voucherPage.totalItems} chiến dịch` : "Đang tải..."}
          </p>
        </div>

        <Button
          type="button"
          data-testid="admin-add-voucher-btn"
          onClick={openCreate}
          className="rounded-full"
        >
          <Plus className="size-4" />
          Tạo mã giảm giá
        </Button>
      </div>

      <form
        onSubmit={(e) => {
          e.preventDefault();
          setSubmittedQ(keyword.trim());
          setPage(1);
        }}
        className="flex flex-wrap gap-2 rounded-3xl border border-[var(--sm-border)] bg-[var(--sm-surface)] p-4 shadow-sm"
      >
        <div className="relative min-w-0 flex-1">
          <Search className="pointer-events-none absolute top-1/2 left-3 size-4 -translate-y-1/2 text-[var(--sm-muted)]" />
          <Input
            value={keyword}
            onChange={(e) => setKeyword(e.target.value)}
            placeholder="Tìm theo mã voucher (ví dụ: SIMMEN10)..."
            className="pl-9"
          />
        </div>
        <Button type="submit" variant="outline">
          Tìm
        </Button>
        {submittedQ ? (
          <Button
            type="button"
            variant="ghost"
            size="sm"
            onClick={() => {
              setKeyword("");
              setSubmittedQ("");
              setPage(1);
            }}
            className="h-9 rounded-full text-xs text-[var(--sm-muted)]"
          >
            <RotateCcw className="size-3.5" />
            Đặt lại
          </Button>
        ) : null}
      </form>

      <div className="overflow-hidden rounded-3xl border border-[var(--sm-border)] bg-[var(--sm-surface)] shadow-sm">
        {loading && !voucherPage ? (
          <div className="space-y-3 p-6">
            {[1, 2, 3].map((i) => (
              <div key={i} className="h-14 animate-pulse rounded-2xl bg-muted" />
            ))}
          </div>
        ) : loadError && !voucherPage ? (
          <div className="p-8">
            <EmptyState
              title="Không thể tải danh sách voucher"
              description={loadError}
              actionLabel="Thử lại"
              onRetry={() => void reload()}
            />
          </div>
        ) : voucherPage && voucherPage.items.length === 0 ? (
          <div className="p-8">
            <EmptyState
              title="Chưa có mã giảm giá phù hợp"
              description={
                submittedQ
                  ? "Không tìm thấy mã ưu đãi khớp với từ khóa."
                  : "Chưa có mã giảm giá nào. Tạo chiến dịch ưu đãi đầu tiên."
              }
              actionLabel={submittedQ ? "Xóa từ khóa" : "Tạo mã giảm giá"}
              onRetry={() => {
                if (submittedQ) {
                  setKeyword("");
                  setSubmittedQ("");
                  setPage(1);
                } else {
                  openCreate();
                }
              }}
            />
          </div>
        ) : (
          <div className={cn("overflow-x-auto", loading && "opacity-60")}>
            <table className="w-full min-w-[740px] text-left text-sm">
              <thead>
                <tr className="border-b border-[var(--sm-border)] text-xs text-[var(--sm-muted)]">
                  <th className="px-5 py-3.5 font-medium">Mã Code</th>
                  <th className="px-4 py-3.5 font-medium">Mức giảm</th>
                  <th className="px-4 py-3.5 font-medium">Đơn tối thiểu</th>
                  <th className="px-4 py-3.5 font-medium">Đã dùng</th>
                  <th className="px-4 py-3.5 font-medium">Hạn sử dụng</th>
                  <th className="px-4 py-3.5 font-medium">Trạng thái</th>
                  <th className="px-5 py-3.5 text-right font-medium">
                    Thao tác
                  </th>
                </tr>
              </thead>
              <tbody className="divide-y divide-[var(--sm-border)]">
                {voucherPage?.items.map((v) => (
                  <tr
                    key={v.voucherId}
                    className="transition-colors hover:bg-muted/40"
                  >
                    <td className="px-5 py-3.5">
                      <span className="font-mono text-sm font-bold tracking-wider text-[var(--sm-gold)]">
                        {v.code}
                      </span>
                    </td>
                    <td className="px-4 py-3.5 text-xs">
                      <span className="sm-tabular font-semibold text-foreground">
                        {v.discountType === "PERCENT"
                          ? `Giảm ${v.discountValue}%`
                          : `Giảm ${formatVnd(v.discountValue)}`}
                      </span>
                      {v.discountType === "PERCENT" && v.maxDiscount ? (
                        <span className="block text-[11px] text-[var(--sm-muted)]">
                          Tối đa {formatVnd(v.maxDiscount)}
                        </span>
                      ) : null}
                    </td>
                    <td className="sm-price px-4 py-3.5 text-xs font-medium">
                      {v.minOrderAmount > 0
                        ? formatVnd(v.minOrderAmount)
                        : "Không yêu cầu"}
                    </td>
                    <td className="sm-tabular px-4 py-3.5 text-xs text-foreground">
                      {v.usedCount} / {v.usageLimit}
                    </td>
                    <td className="px-4 py-3.5 text-xs text-[var(--sm-muted)]">
                      <span>{formatExpiry(v.expiresAt)}</span>
                      {v.expired ? (
                        <span className="ml-1.5 rounded-full bg-destructive/10 px-2 py-0.5 text-[10px] font-semibold text-[var(--sm-crimson)]">
                          Hết hạn
                        </span>
                      ) : null}
                    </td>
                    <td className="px-4 py-3.5">
                      <button
                        type="button"
                        data-testid={`admin-toggle-voucher-${v.voucherId}`}
                        disabled={togglingId === v.voucherId}
                        onClick={() => void handleToggleActive(v)}
                        className={cn(
                          "inline-flex rounded-full px-2.5 py-1 text-[11px] font-semibold transition-colors",
                          v.active
                            ? "bg-emerald-500/10 text-emerald-600 dark:text-emerald-400"
                            : "bg-muted text-[var(--sm-muted)]"
                        )}
                      >
                        {v.active ? "Đang bật" : "Tạm ngưng"}
                      </button>
                    </td>
                    <td className="px-5 py-3.5 text-right">
                      <Button
                        type="button"
                        variant="outline"
                        size="sm"
                        data-testid={`admin-edit-voucher-${v.voucherId}`}
                        onClick={() => openEdit(v)}
                        className="h-8 rounded-full px-3 text-xs"
                      >
                        <Edit3 className="size-3.5" />
                        Sửa
                      </Button>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
      </div>

      {voucherPage && voucherPage.totalPages > 1 ? (
        <div className="flex items-center justify-end gap-2">
          <Button
            type="button"
            variant="outline"
            size="sm"
            disabled={!voucherPage.hasPrevious}
            onClick={() => setPage((p) => Math.max(1, p - 1))}
            className="rounded-full"
          >
            Trước
          </Button>
          <span className="sm-tabular text-xs text-[var(--sm-muted)]">
            Trang {voucherPage.page} / {voucherPage.totalPages}
          </span>
          <Button
            type="button"
            variant="outline"
            size="sm"
            disabled={!voucherPage.hasNext}
            onClick={() => setPage((p) => p + 1)}
            className="rounded-full"
          >
            Sau
          </Button>
        </div>
      ) : null}

      {/* Create / Edit Voucher Dialog */}
      <Dialog open={formOpen} onOpenChange={setFormOpen}>
        <DialogContent className="sm:max-w-lg">
          <DialogHeader>
            <DialogTitle>
              {editing ? `Chỉnh sửa mã ${editing.code}` : "Tạo mã giảm giá mới"}
            </DialogTitle>
            <DialogDescription>
              Thiết lập điều kiện áp dụng, giới hạn lượt và thời hạn chiến dịch.
            </DialogDescription>
          </DialogHeader>
          <form onSubmit={handleSave} className="space-y-4">
            <div className="grid gap-3 sm:grid-cols-2">
              <div>
                <label className="mb-1 block text-xs font-medium">
                  Mã giảm giá *
                </label>
                <Input
                  required
                  maxLength={30}
                  value={code}
                  onChange={(e) => setCode(e.target.value.toUpperCase())}
                  data-testid="admin-voucher-code-input"
                  placeholder="VD: E2ETEST10"
                />
              </div>
              <div>
                <label className="mb-1 block text-xs font-medium">
                  Hình thức giảm *
                </label>
                <select
                  value={discountType}
                  onChange={(e) =>
                    setDiscountType(
                      e.target.value === "FIXED" ? "FIXED" : "PERCENT"
                    )
                  }
                  data-testid="admin-voucher-type-select"
                  className="w-full rounded-lg border border-input bg-background px-3 py-2 text-sm leading-normal outline-none focus:border-[var(--sm-gold)]"
                >
                  <option value="PERCENT">Phần trăm (%)</option>
                  <option value="FIXED">Số tiền cố định (VNĐ)</option>
                </select>
              </div>
            </div>

            <div className="grid gap-3 sm:grid-cols-2">
              <div>
                <label className="mb-1 block text-xs font-medium">
                  {discountType === "PERCENT"
                    ? "Phần trăm giảm (%) *"
                    : "Số tiền giảm (VNĐ) *"}
                </label>
                <Input
                  type="number"
                  min={1}
                  max={discountType === "PERCENT" ? 100 : 1000000000}
                  required
                  value={discountValue}
                  onChange={(e) => setDiscountValue(e.target.value)}
                  data-testid="admin-voucher-value-input"
                />
              </div>
              {discountType === "PERCENT" ? (
                <div>
                  <label className="mb-1 block text-xs font-medium">
                    Giảm tối đa (VNĐ)
                  </label>
                  <Input
                    type="number"
                    min={0}
                    value={maxDiscount}
                    onChange={(e) => setMaxDiscount(e.target.value)}
                    data-testid="admin-voucher-max-input"
                    placeholder="100000"
                  />
                </div>
              ) : (
                <div>
                  <label className="mb-1 block text-xs font-medium">
                    Đơn tối thiểu (VNĐ)
                  </label>
                  <Input
                    type="number"
                    min={0}
                    value={minOrderAmount}
                    onChange={(e) => setMinOrderAmount(e.target.value)}
                    data-testid="admin-voucher-min-input"
                  />
                </div>
              )}
            </div>

            <div className="grid gap-3 sm:grid-cols-2">
              {discountType === "PERCENT" ? (
                <div>
                  <label className="mb-1 block text-xs font-medium">
                    Đơn tối thiểu (VNĐ)
                  </label>
                  <Input
                    type="number"
                    min={0}
                    value={minOrderAmount}
                    onChange={(e) => setMinOrderAmount(e.target.value)}
                    data-testid="admin-voucher-min-input"
                  />
                </div>
              ) : null}
              <div>
                <label className="mb-1 block text-xs font-medium">
                  Giới hạn lượt dùng *
                </label>
                <Input
                  type="number"
                  min={1}
                  required
                  value={usageLimit}
                  onChange={(e) => setUsageLimit(e.target.value)}
                  data-testid="admin-voucher-limit-input"
                />
              </div>
              <div>
                <label className="mb-1 block text-xs font-medium">
                  Ngày hết hạn (tùy chọn)
                </label>
                <Input
                  type="datetime-local"
                  value={expiresAt}
                  onChange={(e) => setExpiresAt(e.target.value)}
                />
              </div>
            </div>

            <label className="flex cursor-pointer items-center gap-2 text-xs font-medium">
              <input
                type="checkbox"
                checked={activeInput}
                onChange={(e) => setActiveInput(e.target.checked)}
                className="size-4 accent-[var(--sm-gold)]"
              />
              <span>Kích hoạt mã giảm giá ngay</span>
            </label>

            <DialogFooter>
              <Button
                type="button"
                variant="outline"
                onClick={() => setFormOpen(false)}
                disabled={saving}
              >
                Hủy
              </Button>
              <Button
                type="submit"
                disabled={saving}
                data-testid="admin-voucher-save-btn"
              >
                {saving ? (
                  <Loader2 className="size-4 animate-spin" />
                ) : editing ? (
                  "Lưu thay đổi"
                ) : (
                  "Tạo mã giảm giá"
                )}
              </Button>
            </DialogFooter>
          </form>
        </DialogContent>
      </Dialog>
    </div>
  );
}
