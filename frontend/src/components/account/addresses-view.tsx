"use client";

import { useEffect, useState, type FormEvent } from "react";
import {
  AlertCircle,
  Loader2,
  MapPin,
  Pencil,
  Plus,
  Star,
  Trash2,
} from "lucide-react";
import { toast } from "sonner";
import { Button } from "@/components/ui/button";
import { Input } from "@/components/ui/input";
import {
  Dialog,
  DialogContent,
  DialogDescription,
  DialogFooter,
  DialogHeader,
  DialogTitle,
} from "@/components/ui/dialog";
import { EmptyState } from "@/components/shared/empty-state";
import { useStorefront } from "@/components/providers/storefront-provider";
import { ApiClientError, apiFetch } from "@/lib/api-client";
import { cn } from "@/lib/utils";
import type { AddressDto, ApiResponse } from "@/types/api";

const MAX_ADDRESSES = 10;
const LABEL_SUGGESTIONS = ["Nhà riêng", "Văn phòng", "Boutique nhận hộ"];

export function AddressesView() {
  const { auth } = useStorefront();

  const [addresses, setAddresses] = useState<AddressDto[]>([]);
  const [loading, setLoading] = useState(true);
  const [loadError, setLoadError] = useState<string | null>(null);
  const [refreshTick, setRefreshTick] = useState(0);

  const [dialogOpen, setDialogOpen] = useState(false);
  const [editing, setEditing] = useState<AddressDto | null>(null);
  const [label, setLabel] = useState("Nhà riêng");
  const [receiverName, setReceiverName] = useState("");
  const [receiverPhone, setReceiverPhone] = useState("");
  const [addressLine, setAddressLine] = useState("");
  const [isDefault, setIsDefault] = useState(false);
  const [formError, setFormError] = useState<string | null>(null);
  const [saving, setSaving] = useState(false);

  const [deleteTarget, setDeleteTarget] = useState<AddressDto | null>(null);
  const [deleting, setDeleting] = useState(false);
  const [settingDefaultId, setSettingDefaultId] = useState<number | null>(null);

  useEffect(() => {
    if (!auth?.authenticated) return;
    let active = true;

    async function loadAddresses() {
      try {
        const res = await apiFetch<ApiResponse<AddressDto[]>>(
          "/api/v1/account/addresses",
          { method: "GET", cache: "no-store" }
        );
        if (!active) return;
        setAddresses(res.data || []);
        setLoadError(null);
      } catch (err) {
        if (!active) return;
        setLoadError(
          err instanceof ApiClientError
            ? err.message
            : "Không thể tải sổ địa chỉ giao hàng lúc này."
        );
      } finally {
        if (active) setLoading(false);
      }
    }

    void loadAddresses();
    return () => {
      active = false;
    };
  }, [auth?.authenticated, refreshTick]);

  function openCreateDialog() {
    setEditing(null);
    setLabel("Nhà riêng");
    setReceiverName(auth?.user?.fullName || "");
    setReceiverPhone(auth?.user?.phone || "");
    setAddressLine("");
    setIsDefault(addresses.length === 0);
    setFormError(null);
    setDialogOpen(true);
  }

  function openEditDialog(addr: AddressDto) {
    setEditing(addr);
    setLabel(addr.label);
    setReceiverName(addr.receiverName);
    setReceiverPhone(addr.receiverPhone);
    setAddressLine(addr.addressLine);
    setIsDefault(addr.isDefault);
    setFormError(null);
    setDialogOpen(true);
  }

  async function handleSubmitForm(e: FormEvent<HTMLFormElement>) {
    e.preventDefault();
    if (saving) return;

    if (!receiverName.trim()) {
      setFormError("Vui lòng nhập họ tên người nhận.");
      return;
    }
    if (!/^0\d{8,10}$/.test(receiverPhone.trim())) {
      setFormError("Số điện thoại phải bắt đầu bằng 0 và gồm 9–11 chữ số.");
      return;
    }
    if (!addressLine.trim()) {
      setFormError("Vui lòng nhập địa chỉ giao hàng chi tiết.");
      return;
    }

    setSaving(true);
    setFormError(null);

    try {
      const payload = {
        label: label.trim() || "Nhà riêng",
        receiverName: receiverName.trim(),
        receiverPhone: receiverPhone.trim(),
        addressLine: addressLine.trim(),
        isDefault,
      };
      if (editing) {
        const res = await apiFetch<ApiResponse<AddressDto>>(
          `/api/v1/account/addresses/${editing.addressId}`,
          {
            method: "PUT",
            headers: { "Content-Type": "application/json" },
            body: JSON.stringify(payload),
          }
        );
        toast.success(res.message || "Đã cập nhật địa chỉ giao hàng.");
      } else {
        const res = await apiFetch<ApiResponse<AddressDto>>(
          "/api/v1/account/addresses",
          {
            method: "POST",
            headers: { "Content-Type": "application/json" },
            body: JSON.stringify(payload),
          }
        );
        toast.success(res.message || "Đã thêm địa chỉ giao hàng mới.");
      }
      setDialogOpen(false);
      setRefreshTick((prev) => prev + 1);
    } catch (err) {
      setFormError(
        err instanceof ApiClientError
          ? err.message
          : "Không thể lưu địa chỉ lúc này."
      );
    } finally {
      setSaving(false);
    }
  }

  async function handleSetDefault(addr: AddressDto) {
    if (settingDefaultId !== null) return;
    setSettingDefaultId(addr.addressId);
    try {
      const res = await apiFetch<ApiResponse<AddressDto>>(
        `/api/v1/account/addresses/${addr.addressId}/default`,
        { method: "PATCH" }
      );
      toast.success(res.message || "Đã đặt làm địa chỉ mặc định.");
      setRefreshTick((prev) => prev + 1);
    } catch (err) {
      toast.error(
        err instanceof ApiClientError
          ? err.message
          : "Không thể đặt địa chỉ mặc định."
      );
    } finally {
      setSettingDefaultId(null);
    }
  }

  async function handleConfirmDelete() {
    if (!deleteTarget || deleting) return;
    setDeleting(true);
    try {
      const res = await apiFetch<ApiResponse<null>>(
        `/api/v1/account/addresses/${deleteTarget.addressId}`,
        { method: "DELETE" }
      );
      toast.success(res.message || "Đã xóa địa chỉ giao hàng.");
      setDeleteTarget(null);
      setRefreshTick((prev) => prev + 1);
    } catch (err) {
      toast.error(
        err instanceof ApiClientError
          ? err.message
          : "Không thể xóa địa chỉ lúc này."
      );
    } finally {
      setDeleting(false);
    }
  }

  return (
    <div className="space-y-6">
      <div className="flex flex-wrap items-center justify-between gap-4 rounded-3xl border border-[var(--sm-border)] bg-[var(--sm-surface)] p-6 shadow-sm">
        <div>
          <p className="text-xs font-semibold tracking-[0.22em] text-[var(--sm-gold)] uppercase">
            Giao hàng nhanh 1 chạm
          </p>
          <h1 className="mt-1 font-heading text-2xl font-medium text-foreground sm:text-3xl">
            Sổ địa chỉ giao hàng
          </h1>
          <p className="mt-1 text-xs text-[var(--sm-muted)]">
            Đã lưu {addresses.length} / {MAX_ADDRESSES} địa chỉ tối đa.
          </p>
        </div>

        <Button
          type="button"
          onClick={openCreateDialog}
          disabled={addresses.length >= MAX_ADDRESSES}
          data-testid="address-add-btn"
          className="h-10 rounded-full bg-[var(--sm-obsidian)] px-5 text-sm font-medium text-[#faf9f6] hover:bg-[var(--sm-obsidian)]/90 dark:bg-[var(--sm-gold)] dark:text-[#0b0d11]"
        >
          <Plus className="size-4" />
          Thêm địa chỉ mới
        </Button>
      </div>

      {loading ? (
        <div className="grid gap-4 sm:grid-cols-2">
          <div className="h-40 animate-pulse rounded-3xl bg-muted" />
          <div className="h-40 animate-pulse rounded-3xl bg-muted" />
        </div>
      ) : loadError && addresses.length === 0 ? (
        <EmptyState
          title="Không thể tải sổ địa chỉ"
          description={loadError}
          actionLabel="Thử lại"
          onRetry={() => {
            setLoadError(null);
            setLoading(true);
            setRefreshTick((n) => n + 1);
          }}
        />
      ) : addresses.length === 0 ? (
        <div className="rounded-3xl border border-[var(--sm-border)] bg-[var(--sm-surface)] p-10 text-center">
          <MapPin
            className="mx-auto size-10 text-[var(--sm-muted)]"
            strokeWidth={1.5}
          />
          <h2 className="mt-3 font-heading text-xl font-medium text-foreground">
            Chưa có địa chỉ giao hàng nào được lưu
          </h2>
          <p className="mt-1 text-sm text-[var(--sm-muted)]">
            Lưu sẵn địa chỉ nhà riêng hoặc văn phòng để tự động điền khi đặt
            hàng.
          </p>
          <Button
            type="button"
            onClick={openCreateDialog}
            className="mt-5 h-10 rounded-full bg-[var(--sm-obsidian)] px-6 text-xs font-medium text-[#faf9f6] dark:bg-[var(--sm-gold)] dark:text-[#0b0d11]"
          >
            <Plus className="size-4" />
            Thêm địa chỉ đầu tiên
          </Button>
        </div>
      ) : (
        <div className="grid gap-4 sm:grid-cols-2">
          {addresses.map((addr) => (
            <article
              key={addr.addressId}
              data-testid={`address-card-${addr.addressId}`}
              className={cn(
                "flex flex-col justify-between rounded-3xl border bg-[var(--sm-surface)] p-5 shadow-sm transition-colors",
                addr.isDefault
                  ? "border-[var(--sm-gold)]"
                  : "border-[var(--sm-border)]"
              )}
            >
              <div className="space-y-2">
                <div className="flex items-center justify-between gap-2">
                  <span className="inline-flex items-center gap-1.5 text-xs font-semibold tracking-wider text-foreground uppercase">
                    <MapPin className="size-3.5 text-[var(--sm-gold)]" />
                    {addr.label}
                  </span>
                  {addr.isDefault ? (
                    <span
                      data-testid="address-default-badge"
                      className="inline-flex items-center gap-1 rounded-full bg-[var(--sm-gold-soft)] px-2.5 py-0.5 text-[11px] font-semibold text-[var(--sm-gold)]"
                    >
                      <Star className="size-3 fill-current" />
                      Mặc định
                    </span>
                  ) : null}
                </div>

                <p className="text-sm font-semibold text-foreground">
                  {addr.receiverName} • {addr.receiverPhone}
                </p>
                <p className="text-xs leading-relaxed text-[var(--sm-muted)]">
                  {addr.addressLine}
                </p>
              </div>

              <div className="mt-4 flex flex-wrap items-center gap-2 border-t border-[var(--sm-border)] pt-3">
                {!addr.isDefault ? (
                  <Button
                    type="button"
                    variant="outline"
                    size="sm"
                    disabled={settingDefaultId !== null}
                    onClick={() => void handleSetDefault(addr)}
                    data-testid={`address-set-default-${addr.addressId}`}
                    className="h-8 rounded-full text-xs"
                  >
                    {settingDefaultId === addr.addressId ? (
                      <>
                        <Loader2 className="size-3.5 animate-spin" />
                        Đang cập nhật...
                      </>
                    ) : (
                      "Đặt mặc định"
                    )}
                  </Button>
                ) : null}
                <Button
                  type="button"
                  variant="ghost"
                  size="sm"
                  onClick={() => openEditDialog(addr)}
                  className="h-8 rounded-full text-xs"
                >
                  <Pencil className="size-3.5" />
                  Sửa
                </Button>
                <Button
                  type="button"
                  variant="ghost"
                  size="sm"
                  onClick={() => setDeleteTarget(addr)}
                  data-testid={`address-delete-${addr.addressId}`}
                  className="ml-auto h-8 rounded-full text-xs text-destructive hover:bg-destructive/10 hover:text-destructive"
                >
                  <Trash2 className="size-3.5" />
                  Xóa
                </Button>
              </div>
            </article>
          ))}
        </div>
      )}

      {/* Add / Edit Dialog */}
      <Dialog open={dialogOpen} onOpenChange={setDialogOpen}>
        <DialogContent>
          <DialogHeader>
            <DialogTitle>
              {editing ? "Chỉnh sửa địa chỉ giao hàng" : "Thêm địa chỉ mới"}
            </DialogTitle>
            <DialogDescription>
              Địa chỉ mặc định sẽ được tự động chọn sẵn tại bước Checkout.
            </DialogDescription>
          </DialogHeader>

          <form onSubmit={handleSubmitForm} noValidate className="space-y-4">
            {formError ? (
              <div
                role="alert"
                className="flex items-start gap-2 rounded-xl border border-destructive/30 bg-destructive/10 px-3 py-2 text-xs text-destructive"
              >
                <AlertCircle className="mt-0.5 size-4 shrink-0" />
                <span>{formError}</span>
              </div>
            ) : null}

            <div className="space-y-1.5">
              <label
                htmlFor="addr-label"
                className="block text-xs font-semibold tracking-wider uppercase"
              >
                Nhãn gợi nhớ
              </label>
              <Input
                id="addr-label"
                value={label}
                onChange={(e) => setLabel(e.target.value)}
                placeholder="Nhà riêng / Văn phòng"
                className="h-10 rounded-xl"
              />
              <div className="flex flex-wrap gap-1.5 pt-0.5">
                {LABEL_SUGGESTIONS.map((item) => (
                  <button
                    key={item}
                    type="button"
                    onClick={() => setLabel(item)}
                    className="rounded-full border border-[var(--sm-border)] px-2.5 py-0.5 text-[11px] text-[var(--sm-muted)] hover:border-[var(--sm-gold)] hover:text-foreground"
                  >
                    {item}
                  </button>
                ))}
              </div>
            </div>

            <div className="grid gap-3 sm:grid-cols-2">
              <div className="space-y-1.5">
                <label
                  htmlFor="addr-name"
                  className="block text-xs font-semibold tracking-wider uppercase"
                >
                  Họ tên người nhận *
                </label>
                <Input
                  id="addr-name"
                  value={receiverName}
                  onChange={(e) => setReceiverName(e.target.value)}
                  className="h-10 rounded-xl"
                />
              </div>
              <div className="space-y-1.5">
                <label
                  htmlFor="addr-phone"
                  className="block text-xs font-semibold tracking-wider uppercase"
                >
                  Số điện thoại *
                </label>
                <Input
                  id="addr-phone"
                  type="tel"
                  value={receiverPhone}
                  onChange={(e) => setReceiverPhone(e.target.value)}
                  placeholder="0901234567"
                  className="h-10 rounded-xl"
                />
              </div>
            </div>

            <div className="space-y-1.5">
              <label
                htmlFor="addr-line"
                className="block text-xs font-semibold tracking-wider uppercase"
              >
                Địa chỉ chi tiết *
              </label>
              <Input
                id="addr-line"
                value={addressLine}
                onChange={(e) => setAddressLine(e.target.value)}
                placeholder="Số nhà, đường, phường/xã, quận/huyện, tỉnh/thành"
                className="h-10 rounded-xl"
              />
            </div>

            <label className="flex cursor-pointer items-center gap-2 text-xs text-foreground">
              <input
                type="checkbox"
                checked={isDefault}
                onChange={(e) => setIsDefault(e.target.checked)}
                className="accent-[var(--sm-gold)]"
              />
              <span>Đặt làm địa chỉ giao hàng mặc định</span>
            </label>

            <DialogFooter>
              <Button
                type="button"
                variant="outline"
                onClick={() => setDialogOpen(false)}
                disabled={saving}
              >
                Hủy
              </Button>
              <Button
                type="submit"
                disabled={saving}
                data-testid="address-save-btn"
              >
                {saving ? (
                  <>
                    <Loader2 className="size-4 animate-spin" />
                    Đang lưu...
                  </>
                ) : (
                  "Lưu địa chỉ"
                )}
              </Button>
            </DialogFooter>
          </form>
        </DialogContent>
      </Dialog>

      {/* Delete Confirm Dialog */}
      <Dialog
        open={Boolean(deleteTarget)}
        onOpenChange={(open) => {
          if (!open) setDeleteTarget(null);
        }}
      >
        <DialogContent>
          <DialogHeader>
            <DialogTitle>Xóa địa chỉ &ldquo;{deleteTarget?.label}&rdquo;?</DialogTitle>
            <DialogDescription>
              Địa chỉ này sẽ bị gỡ khỏi sổ địa chỉ của bạn.
            </DialogDescription>
          </DialogHeader>
          <DialogFooter>
            <Button
              type="button"
              variant="outline"
              onClick={() => setDeleteTarget(null)}
              disabled={deleting}
            >
              Giữ lại
            </Button>
            <Button
              type="button"
              variant="destructive"
              onClick={() => void handleConfirmDelete()}
              disabled={deleting}
              data-testid="address-delete-confirm"
            >
              {deleting ? (
                <>
                  <Loader2 className="size-4 animate-spin" />
                  Đang xóa...
                </>
              ) : (
                "Xác nhận xóa"
              )}
            </Button>
          </DialogFooter>
        </DialogContent>
      </Dialog>
    </div>
  );
}
