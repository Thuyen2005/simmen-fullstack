"use client";

import { useState, type FormEvent } from "react";
import Link from "next/link";
import { useSearchParams } from "next/navigation";
import {
  AlertCircle,
  ChevronRight,
  CheckCircle2,
  Loader2,
  PackageSearch,
  Search,
  ShieldCheck,
  XCircle,
} from "lucide-react";
import { Button } from "@/components/ui/button";
import { Input } from "@/components/ui/input";
import { useStorefront } from "@/components/providers/storefront-provider";
import { SimmenImage } from "@/components/shared/simmen-image";
import { ApiClientError, apiFetch } from "@/lib/api-client";
import { formatVnd } from "@/lib/format";
import { useMounted } from "@/lib/use-mounted";
import { cn } from "@/lib/utils";
import type { ApiResponse, OrderTrackDto } from "@/types/api";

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

export function TrackOrderView() {
  const mounted = useMounted();
  const searchParams = useSearchParams();
  const initialOrderId = searchParams.get("orderId") || "";
  const { auth } = useStorefront();

  const [orderIdInput, setOrderIdInput] = useState(initialOrderId);
  const [contactInput, setContactInput] = useState("");
  const [contactTouched, setContactTouched] = useState(false);
  const [result, setResult] = useState<OrderTrackDto | null>(null);
  const [errorMsg, setErrorMsg] = useState<string | null>(null);
  const [searching, setSearching] = useState(false);

  const effectiveContact = contactTouched
    ? contactInput
    : contactInput ||
      (mounted ? auth?.user?.phone || auth?.user?.email || "" : "");

  async function handleSubmit(e: FormEvent<HTMLFormElement>) {
    e.preventDefault();
    if (searching) return;

    const cleanId = orderIdInput.trim().replace(/^#/, "");
    const cleanContact = effectiveContact.trim();
    if (!/^\d+$/.test(cleanId)) {
      setErrorMsg("Vui lòng nhập mã đơn hàng hợp lệ (chỉ gồm chữ số).");
      return;
    }
    if (!cleanContact) {
      setErrorMsg("Vui lòng nhập Số điện thoại hoặc Email đặt hàng.");
      return;
    }

    setSearching(true);
    setErrorMsg(null);

    try {
      const res = await apiFetch<ApiResponse<OrderTrackDto>>(
        `/api/v1/orders/track?orderId=${encodeURIComponent(cleanId)}&contact=${encodeURIComponent(cleanContact)}`,
        { method: "GET", cache: "no-store" }
      );
      setResult(res.data);
    } catch (err) {
      setResult(null);
      setErrorMsg(
        err instanceof ApiClientError
          ? err.message
          : "Không tìm thấy đơn hàng khớp với thông tin đã nhập."
      );
    } finally {
      setSearching(false);
    }
  }

  return (
    <section className="mx-auto max-w-4xl px-4 py-10 sm:px-6 lg:py-14">
      <div className="mb-8 space-y-2 text-center">
        <p className="text-xs font-semibold tracking-[0.22em] text-[var(--sm-gold)] uppercase">
          SIMMEN Order Tracking
        </p>
        <h1 className="font-heading text-3xl font-medium tracking-tight text-foreground sm:text-4xl">
          Tra cứu hành trình đơn hàng
        </h1>
        <p className="mx-auto max-w-xl text-sm text-[var(--sm-muted)]">
          Nhập mã đơn hàng cùng số điện thoại hoặc email đặt hàng để xem tiến độ
          xử lý theo thời gian thực.
        </p>
      </div>

      {/* Search Card */}
      <form
        onSubmit={handleSubmit}
        noValidate
        className="rounded-3xl border border-[var(--sm-border)] bg-[var(--sm-surface)] p-6 shadow-sm sm:p-8"
      >
        <div className="grid gap-4 sm:grid-cols-12">
          <div className="space-y-1.5 sm:col-span-4">
            <label
              htmlFor="track-order-id"
              className="block text-xs font-semibold tracking-wider text-foreground uppercase"
            >
              Mã đơn hàng *
            </label>
            <Input
              id="track-order-id"
              value={orderIdInput}
              onChange={(e) => setOrderIdInput(e.target.value)}
              placeholder="Ví dụ: 601"
              className="h-11 rounded-xl"
            />
          </div>

          <div className="space-y-1.5 sm:col-span-5">
            <label
              htmlFor="track-contact"
              className="block text-xs font-semibold tracking-wider text-foreground uppercase"
            >
              Số điện thoại hoặc Email *
            </label>
            <Input
              id="track-contact"
              value={effectiveContact}
              onChange={(e) => {
                setContactTouched(true);
                setContactInput(e.target.value);
              }}
              placeholder="0901234567 hoặc email@simmen.vn"
              className="h-11 rounded-xl"
            />
          </div>

          <div className="flex items-end sm:col-span-3">
            <Button
              type="submit"
              disabled={searching}
              data-testid="track-submit"
              className="h-11 w-full rounded-xl bg-[var(--sm-obsidian)] text-sm font-medium text-[#faf9f6] hover:bg-[var(--sm-obsidian)]/90 dark:bg-[var(--sm-gold)] dark:text-[#0b0d11]"
            >
              {searching ? (
                <>
                  <Loader2 className="size-4 animate-spin" />
                  Đang tìm...
                </>
              ) : (
                <>
                  <Search className="size-4" />
                  Tra cứu ngay
                </>
              )}
            </Button>
          </div>
        </div>

        <div className="mt-4 flex flex-wrap items-center justify-between gap-2 text-xs text-[var(--sm-muted)]">
          <div className="flex items-center gap-2">
            <ShieldCheck className="size-4 shrink-0 text-[var(--sm-gold)]" />
            <span>
              Thông tin người nhận được che một phần tự động để bảo vệ quyền
              riêng tư khách hàng.
            </span>
          </div>

          {mounted && auth?.authenticated ? (
            <Link
              href="/account/orders"
              data-testid="track-account-orders-link"
              className="inline-flex items-center gap-1 font-medium text-[var(--sm-gold)] hover:underline"
            >
              <span>Xem toàn bộ đơn hàng của bạn</span>
              <ChevronRight className="size-3.5" strokeWidth={1.6} />
            </Link>
          ) : null}
        </div>
      </form>

      {errorMsg ? (
        <div
          role="alert"
          data-testid="track-error"
          className="mt-6 flex items-start gap-2.5 rounded-2xl border border-destructive/30 bg-destructive/10 p-4 text-sm text-destructive"
        >
          <AlertCircle className="mt-0.5 size-5 shrink-0" />
          <span>{errorMsg}</span>
        </div>
      ) : null}

      {result ? (
        <div
          data-testid="track-result"
          className="mt-8 space-y-6 rounded-3xl border border-[var(--sm-border)] bg-[var(--sm-surface)] p-6 shadow-sm sm:p-8"
        >
          <div className="flex flex-wrap items-start justify-between gap-4 border-b border-[var(--sm-border)] pb-5">
            <div>
              <p className="text-xs font-semibold tracking-[0.2em] text-[var(--sm-gold)] uppercase">
                Đơn hàng #{result.orderId}
              </p>
              <h2 className="mt-1 font-heading text-2xl font-medium text-foreground">
                {result.statusLabel}
              </h2>
              <p className="mt-1 text-xs text-[var(--sm-muted)]">
                Ngày đặt: {formatOrderDate(result.orderDate)} •{" "}
                {result.paymentMethod} • {result.paymentStatusLabel}
              </p>
            </div>

            <div className="text-right">
              <p className="text-xs text-[var(--sm-muted)] uppercase">
                Tổng đơn hàng ({result.totalItemsCount} sản phẩm)
              </p>
              <p className="sm-price text-xl font-semibold">
                {formatVnd(result.totalAmount)}
              </p>
            </div>
          </div>

          <div className="grid gap-4 rounded-2xl border border-[var(--sm-border)] bg-background/60 p-4 text-sm sm:grid-cols-2">
            <div>
              <p className="text-xs font-semibold tracking-wider text-[var(--sm-muted)] uppercase">
                Người nhận (đã che bảo mật)
              </p>
              <p className="mt-1 font-medium text-foreground">
                {result.maskedReceiverName}
              </p>
              <p className="text-[var(--sm-muted)]">
                {result.maskedReceiverPhone}
              </p>
            </div>
            <div>
              <p className="text-xs font-semibold tracking-wider text-[var(--sm-muted)] uppercase">
                Khu vực giao hàng
              </p>
              <p className="mt-1 text-foreground">
                {result.maskedShippingAddress}
              </p>
            </div>
          </div>

          <ol className="grid gap-3 sm:grid-cols-2 lg:grid-cols-4">
            {result.timeline.map((step) => {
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

          <div className="divide-y divide-[var(--sm-border)] rounded-2xl border border-[var(--sm-border)]">
            {result.items.map((item) => (
              <div
                key={item.detailId}
                className="flex items-center justify-between gap-3 p-3.5"
              >
                <div className="flex min-w-0 items-center gap-3">
                  <div className="relative size-12 shrink-0 overflow-hidden rounded-xl border border-[var(--sm-border)] bg-muted">
                    <SimmenImage
                      src={item.image}
                      alt={item.productName}
                      fill
                      sizes="48px"
                      className="object-cover"
                    />
                  </div>
                  <div className="min-w-0">
                    <p className="truncate text-sm font-medium text-foreground">
                      {item.productName}
                    </p>
                    <p className="text-xs text-[var(--sm-muted)]">
                      {item.size ? `Size ${item.size} • ` : ""}SL:{" "}
                      {item.quantity}
                    </p>
                  </div>
                </div>
                <span className="sm-price shrink-0 text-sm font-semibold">
                  {formatVnd(item.subTotal)}
                </span>
              </div>
            ))}
          </div>
        </div>
      ) : !errorMsg ? (
        <div className="mt-8 rounded-3xl border border-dashed border-[var(--sm-border)] p-8 text-center">
          <PackageSearch
            className="mx-auto size-10 text-[var(--sm-muted)]"
            strokeWidth={1.4}
          />
          <p className="mt-3 text-sm text-[var(--sm-muted)]">
            Bạn đã có tài khoản SIMMEN?{" "}
            <Link
              href="/account/orders"
              className="font-semibold text-[var(--sm-gold)] hover:underline"
            >
              Xem toàn bộ lịch sử đơn hàng
            </Link>{" "}
            của bạn tại Member Hub.
          </p>
        </div>
      ) : null}
    </section>
  );
}
