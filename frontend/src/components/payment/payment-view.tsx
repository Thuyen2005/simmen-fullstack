"use client";

import { useEffect, useRef, useState } from "react";
import Link from "next/link";
import {
  AlertCircle,
  ArrowLeft,
  CheckCircle2,
  Clock,
  Copy,
  CreditCard,
  ExternalLink,
  Loader2,
  Printer,
  RefreshCw,
  ShieldCheck,
  Sparkles,
} from "lucide-react";
import { toast } from "sonner";
import { Button } from "@/components/ui/button";
import { PrintInvoiceHeader } from "@/components/shared/print-invoice-header";
import { useStorefront } from "@/components/providers/storefront-provider";
import { ApiClientError, apiFetch } from "@/lib/api-client";
import { copyTextToClipboard } from "@/lib/clipboard";
import { formatVnd } from "@/lib/format";
import { useMounted } from "@/lib/use-mounted";
import type {
  ApiResponse,
  OrderDetailDto,
  PaymentInfoDto,
  PaymentStatusPollDto,
} from "@/types/api";

function formatCountdown(totalSeconds: number): string {
  const clamped = Math.max(0, totalSeconds);
  const mins = Math.floor(clamped / 60);
  const secs = clamped % 60;
  return `${String(mins).padStart(2, "0")}:${String(secs).padStart(2, "0")}`;
}

function formatBankLabel(bankId: string): string {
  const normalized = bankId.trim().toUpperCase();
  const bankNames: Record<string, string> = {
    MB: "MB Bank (MB)",
    VCB: "Vietcombank (VCB)",
    TCB: "Techcombank (TCB)",
    ACB: "ACB",
    BIDV: "BIDV",
    VPB: "VPBank (VPB)",
    TPB: "TPBank (TPB)",
  };
  return bankNames[normalized] ?? normalized;
}

export function PaymentView({ orderId }: { orderId: number }) {
  const mounted = useMounted();
  const { auth, loadingSession } = useStorefront();

  const [paymentInfo, setPaymentInfo] = useState<PaymentInfoDto | null>(null);
  const [orderDetail, setOrderDetail] = useState<OrderDetailDto | null>(null);
  const [loading, setLoading] = useState(true);
  const [errorMsg, setErrorMsg] = useState<string | null>(null);
  const [remainingSeconds, setRemainingSeconds] = useState<number | null>(null);
  const [confirmingSandbox, setConfirmingSandbox] = useState(false);
  const [refreshTick, setRefreshTick] = useState(0);
  const expiryTriggeredRef = useRef(false);

  const isAuthenticated = mounted && Boolean(auth?.authenticated && auth.user);

  const triggerReload = () => {
    setLoading(true);
    setErrorMsg(null);
    setRefreshTick((prev) => prev + 1);
  };

  useEffect(() => {
    if (!isAuthenticated) return;
    let active = true;

    async function fetchPaymentData() {
      try {
        const [payRes, orderRes] = await Promise.all([
          apiFetch<ApiResponse<PaymentInfoDto>>(`/api/v1/payments/${orderId}`, {
            method: "GET",
            cache: "no-store",
          }),
          apiFetch<ApiResponse<OrderDetailDto>>(`/api/v1/orders/${orderId}`, {
            method: "GET",
            cache: "no-store",
          }),
        ]);
        if (!active) return;
        setPaymentInfo(payRes.data);
        setOrderDetail(orderRes.data);
        setErrorMsg(null);
        const secs = Math.max(
          0,
          Math.floor((payRes.data.expiresAtEpochMs - Date.now()) / 1000)
        );
        if (payRes.data.paymentStatus === "PENDING" && secs > 0) {
          expiryTriggeredRef.current = false;
        }
        setRemainingSeconds(secs);
      } catch (err) {
        if (!active) return;
        setErrorMsg(
          err instanceof ApiClientError
            ? err.message
            : "Không thể tải thông tin thanh toán cho đơn hàng này."
        );
      } finally {
        if (active) setLoading(false);
      }
    }

    void fetchPaymentData();
    return () => {
      active = false;
    };
  }, [isAuthenticated, orderId, refreshTick]);

  // Countdown tick while payment is PENDING
  useEffect(() => {
    if (!paymentInfo || paymentInfo.paymentStatus !== "PENDING") return;
    const expiresAt = paymentInfo.expiresAtEpochMs;
    const timer = window.setInterval(() => {
      const next = Math.max(0, Math.floor((expiresAt - Date.now()) / 1000));
      setRemainingSeconds(next);
      if (next === 0 && !expiryTriggeredRef.current) {
        expiryTriggeredRef.current = true;
        setRefreshTick((prev) => prev + 1);
      }
    }, 1000);
    return () => window.clearInterval(timer);
  }, [paymentInfo]);

  // Smart auto-polling every 4 seconds + instant check when user returns to tab
  useEffect(() => {
    if (
      !isAuthenticated ||
      !paymentInfo ||
      paymentInfo.paymentStatus !== "PENDING" ||
      paymentInfo.orderStatus !== 0
    ) {
      return;
    }

    async function pollStatus() {
      if (typeof document !== "undefined" && document.hidden) return;
      try {
        const wrapped = await apiFetch<ApiResponse<PaymentStatusPollDto>>(
          `/api/v1/payments/${orderId}/status`,
          { method: "GET", cache: "no-store" }
        );
        const poll = wrapped.data;
        if (poll.paymentStatus !== "PENDING") {
          setRefreshTick((prev) => prev + 1);
        }
      } catch {
        // Silent retry on transient poll failure
      }
    }

    const onVisibilityChange = () => {
      if (!document.hidden) {
        void pollStatus();
      }
    };

    const intervalId = window.setInterval(() => {
      void pollStatus();
    }, 4000);
    document.addEventListener("visibilitychange", onVisibilityChange);

    return () => {
      window.clearInterval(intervalId);
      document.removeEventListener("visibilitychange", onVisibilityChange);
    };
  }, [isAuthenticated, orderId, paymentInfo]);

  async function copyValue(label: string, value: string) {
    const ok = await copyTextToClipboard(value);
    if (ok) {
      toast.success(`Đã sao chép ${label}`);
    } else {
      toast.error(`Không thể sao chép ${label}. Vui lòng chọn và copy thủ công.`);
    }
  }

  async function handleSandboxConfirm() {
    if (confirmingSandbox) return;
    setConfirmingSandbox(true);
    try {
      const res = await apiFetch<ApiResponse<PaymentInfoDto>>(
        `/api/v1/payments/${orderId}/sandbox-confirm`,
        { method: "POST" }
      );
      setPaymentInfo(res.data);
      toast.success(res.message || "Đã xác nhận thanh toán thành công!");
      setRefreshTick((prev) => prev + 1);
    } catch (err) {
      toast.error(
        err instanceof ApiClientError
          ? err.message
          : "Không thể xác nhận thanh toán lúc này."
      );
    } finally {
      setConfirmingSandbox(false);
    }
  }

  if (!mounted || loadingSession) {
    return (
      <section className="mx-auto max-w-5xl px-4 py-10 sm:px-6">
        <div className="h-80 animate-pulse rounded-3xl bg-muted" />
      </section>
    );
  }

  if (!isAuthenticated) {
    return (
      <section className="mx-auto max-w-lg px-4 py-14 sm:px-6">
        <div className="rounded-3xl border border-[var(--sm-border)] bg-[var(--sm-surface)] p-8 text-center shadow-sm">
          <ShieldCheck className="mx-auto size-10 text-[var(--sm-gold)]" />
          <h1 className="mt-4 font-heading text-2xl font-medium text-foreground">
            Đăng nhập để thanh toán đơn #{orderId}
          </h1>
          <p className="mt-2 text-sm text-[var(--sm-muted)]">
            Vì lý do bảo mật, thông tin giao dịch chỉ hiển thị với chủ sở hữu đơn
            hàng.
          </p>
          <Link
            href={`/login?next=${encodeURIComponent(`/payment/${orderId}`)}`}
            className="mt-6 inline-flex h-10 items-center justify-center rounded-full bg-[var(--sm-obsidian)] px-6 text-sm font-medium text-[#faf9f6] dark:bg-[var(--sm-gold)] dark:text-[#0b0d11]"
          >
            Đăng nhập ngay
          </Link>
        </div>
      </section>
    );
  }

  if (loading) {
    return (
      <section className="mx-auto max-w-5xl px-4 py-10 sm:px-6">
        <div className="grid gap-6 lg:grid-cols-12">
          <div className="h-96 animate-pulse rounded-3xl bg-muted lg:col-span-6" />
          <div className="h-96 animate-pulse rounded-3xl bg-muted lg:col-span-6" />
        </div>
      </section>
    );
  }

  if (errorMsg || !paymentInfo) {
    return (
      <section className="mx-auto max-w-lg px-4 py-14 sm:px-6">
        <div className="space-y-4 rounded-3xl border border-destructive/30 bg-destructive/5 p-8 text-center">
          <AlertCircle className="mx-auto size-10 text-destructive" />
          <h1 className="font-heading text-2xl font-medium text-foreground">
            Không thể tải giao dịch
          </h1>
          <p className="text-sm text-[var(--sm-muted)]">
            {errorMsg || "Đơn hàng không tồn tại hoặc không có giao dịch trực tuyến."}
          </p>
          <div className="flex flex-wrap justify-center gap-3 pt-2">
            <Button
              type="button"
              variant="outline"
              onClick={triggerReload}
              className="rounded-full"
            >
              <RefreshCw className="size-4" />
              Thử lại
            </Button>
            <Link
              href="/products"
              className="inline-flex h-9 items-center justify-center rounded-full bg-[var(--sm-obsidian)] px-5 text-sm font-medium text-[#faf9f6] dark:bg-[var(--sm-gold)] dark:text-[#0b0d11]"
            >
              Quay về cửa hàng
            </Link>
          </div>
        </div>
      </section>
    );
  }

  const isPaid = paymentInfo.paymentStatus === "PAID";
  const isExpiredOrCancelled =
    paymentInfo.paymentStatus === "EXPIRED" ||
    paymentInfo.paymentStatus === "CANCELLED" ||
    paymentInfo.orderStatus === 3;
  const transferContent = `SIMMEN ${paymentInfo.txnRef}`;

  return (
    <section className="mx-auto max-w-5xl px-4 py-8 sm:px-6 lg:py-12">
      {/* Top Breadcrumb */}
      <div
        data-no-print="true"
        className="mb-6 flex flex-wrap items-center justify-between gap-3"
      >
        <Link
          href="/products"
          className="group inline-flex items-center gap-2 text-xs font-medium tracking-wider text-[var(--sm-muted)] uppercase transition-colors hover:text-[var(--sm-gold)]"
        >
          <ArrowLeft
            className="size-3.5 transition-transform duration-200 group-hover:-translate-x-0.5"
            strokeWidth={1.6}
          />
          Tiếp tục mua sắm
        </Link>
        <span className="text-xs font-medium text-[var(--sm-muted)]">
          Mã giao dịch: <strong className="font-mono text-foreground">{paymentInfo.txnRef}</strong>
        </span>
      </div>

      {/* Print-only Letterhead */}
      <PrintInvoiceHeader
        subtitle="Biên lai xác nhận thanh toán & đơn hàng"
        primaryMeta={`Đơn hàng #${paymentInfo.orderId}`}
        secondaryMeta={`Mã GD: ${paymentInfo.txnRef}`}
        className="mb-6"
      />

      {isPaid ? (
        /* PAID RECEIPT VIEW */
        <div
          data-print-card="true"
          data-testid="payment-paid-receipt"
          className="mx-auto max-w-3xl space-y-6 rounded-3xl border border-[var(--sm-border)] bg-[var(--sm-surface)] p-6 shadow-sm sm:p-10"
        >
          <div className="flex flex-wrap items-start justify-between gap-4 border-b border-[var(--sm-border)] pb-6">
            <div className="flex items-start gap-3.5">
              <div className="flex size-12 shrink-0 items-center justify-center rounded-full bg-emerald-500/15 text-emerald-600 dark:text-emerald-400">
                <CheckCircle2 className="size-7" />
              </div>
              <div>
                <span className="inline-flex items-center gap-1 rounded-full bg-emerald-500/15 px-2.5 py-0.5 text-[11px] font-semibold text-emerald-700 dark:text-emerald-300">
                  {paymentInfo.paymentStatusLabel}
                </span>
                <h1 className="mt-2 font-heading text-2xl font-medium text-foreground sm:text-3xl">
                  Thanh toán thành công đơn #{paymentInfo.orderId}
                </h1>
                <p className="mt-1 text-sm text-[var(--sm-muted)]">
                  Phương thức: <strong>{paymentInfo.provider}</strong>
                  {paymentInfo.gatewayTransNo
                    ? ` • Mã đối soát: ${paymentInfo.gatewayTransNo}`
                    : ""}
                </p>
              </div>
            </div>

            <Button
              type="button"
              variant="outline"
              onClick={() => window.print()}
              data-no-print="true"
              data-testid="payment-print-btn"
              className="rounded-full"
            >
              <Printer className="size-4" />
              In biên lai
            </Button>
          </div>

          {orderDetail ? (
            <>
              <div className="grid gap-4 rounded-2xl border border-[var(--sm-border)] bg-background/60 p-4 text-sm sm:grid-cols-2">
                <div>
                  <p className="text-xs font-semibold tracking-wider text-[var(--sm-muted)] uppercase">
                    Khách hàng
                  </p>
                  <p className="mt-1 font-medium text-foreground">
                    {orderDetail.receiverName}
                  </p>
                  <p className="text-[var(--sm-muted)]">{orderDetail.receiverPhone}</p>
                </div>
                <div>
                  <p className="text-xs font-semibold tracking-wider text-[var(--sm-muted)] uppercase">
                    Địa chỉ giao hàng
                  </p>
                  <p className="mt-1 text-foreground">
                    {orderDetail.shippingAddress}
                  </p>
                </div>
              </div>

              <div className="divide-y divide-[var(--sm-border)] rounded-2xl border border-[var(--sm-border)]">
                {orderDetail.items.map((item) => (
                  <div
                    key={item.detailId}
                    className="flex items-center justify-between gap-3 p-3.5 text-sm"
                  >
                    <div className="min-w-0">
                      <p className="truncate font-medium text-foreground">
                        {item.productName}
                      </p>
                      <p className="text-xs text-[var(--sm-muted)]">
                        {item.size ? `Size ${item.size}` : ""}
                        {item.colorName ? ` • ${item.colorName}` : ""} ×{" "}
                        {item.quantity}
                      </p>
                    </div>
                    <span className="sm-price shrink-0 font-medium">
                      {formatVnd(item.subTotal)}
                    </span>
                  </div>
                ))}
              </div>
            </>
          ) : null}

          <div className="flex items-center justify-between rounded-2xl border border-[var(--sm-border)] bg-background/60 px-4 py-3 text-base font-semibold">
            <span>Số tiền đã thanh toán</span>
            <span className="sm-price text-xl">{formatVnd(paymentInfo.amount)}</span>
          </div>

          <div data-no-print="true" className="flex flex-wrap gap-3 pt-2">
            <Link
              href={`/account/orders/${paymentInfo.orderId}`}
              className="inline-flex h-10 items-center justify-center rounded-full bg-[var(--sm-obsidian)] px-5 text-sm font-medium text-[#faf9f6] dark:bg-[var(--sm-gold)] dark:text-[#0b0d11]"
            >
              Xem chi tiết đơn hàng
            </Link>
            <Link
              href={`/track-order?orderId=${paymentInfo.orderId}`}
              className="inline-flex h-10 items-center justify-center rounded-full border border-[var(--sm-border)] px-5 text-sm font-medium text-foreground transition-colors hover:border-[var(--sm-gold)]"
            >
              Tra cứu hành trình đơn
            </Link>
            <Link
              href="/products"
              className="inline-flex h-10 items-center justify-center rounded-full border border-[var(--sm-border)] px-5 text-sm font-medium text-foreground transition-colors hover:border-[var(--sm-gold)]"
            >
              Tiếp tục mua sắm
            </Link>
          </div>
        </div>
      ) : (
        /* PENDING / EXPIRED / CANCELLED PAYMENT WORKSPACE */
        <div className="grid gap-8 lg:grid-cols-12">
          {/* Left: QR / VNPay Card */}
          <div className="min-w-0 space-y-5 rounded-3xl border border-[var(--sm-border)] bg-[var(--sm-surface)] p-6 shadow-sm lg:col-span-6">
            <div className="flex items-center justify-between border-b border-[var(--sm-border)] pb-4">
              <div>
                <p className="text-xs font-semibold tracking-[0.2em] text-[var(--sm-gold)] uppercase">
                  Đơn hàng #{paymentInfo.orderId}
                </p>
                <h1 className="mt-1 font-heading text-2xl font-medium text-foreground">
                  {paymentInfo.provider === "VNPAY"
                    ? "Thanh toán qua cổng VNPay"
                    : "Quét mã VietQR để thanh toán"}
                </h1>
              </div>

              {!isExpiredOrCancelled && remainingSeconds !== null ? (
                <div
                  data-testid="payment-countdown"
                  className="inline-flex items-center gap-1.5 rounded-full border border-[var(--sm-gold)]/40 bg-[var(--sm-gold-soft)] px-3 py-1.5 text-xs font-semibold text-[var(--sm-gold)]"
                >
                  <Clock className="size-3.5" />
                  <span className="sm-tabular">
                    {formatCountdown(remainingSeconds)}
                  </span>
                </div>
              ) : null}
            </div>

            {isExpiredOrCancelled ? (
              <div className="rounded-2xl border border-destructive/30 bg-destructive/10 p-5 text-sm text-destructive">
                <p className="font-semibold">
                  Giao dịch đã hết hạn hoặc đơn hàng đã hủy ({paymentInfo.paymentStatusLabel})
                </p>
                <p className="mt-1 text-xs">
                  Nếu bạn đã chuyển khoản sau thời gian hết hạn, vui lòng liên hệ
                  CSKH SIMMEN kèm mã giao dịch {paymentInfo.txnRef}.
                </p>
              </div>
            ) : (
              <>
                <div className="flex flex-col items-center rounded-2xl border border-[var(--sm-border)] bg-white p-5 text-zinc-900">
                  {/* eslint-disable-next-line @next/next/no-img-element */}
                  <img
                    src={paymentInfo.vietqrImageUrl}
                    alt={`Mã VietQR thanh toán đơn #${paymentInfo.orderId}`}
                    data-testid="payment-qr-img"
                    className="size-64 max-w-full rounded-xl object-contain"
                  />
                  <p className="mt-3 text-center text-xs font-medium text-zinc-600">
                    Mở ứng dụng Ngân hàng / Ví điện tử bất kỳ để quét mã Napas 24/7
                  </p>
                </div>

                {paymentInfo.provider === "VNPAY" &&
                paymentInfo.vnpayEnabled &&
                paymentInfo.vnpayUrl ? (
                  <a
                    href={paymentInfo.vnpayUrl}
                    className="inline-flex h-11 w-full items-center justify-center gap-2 rounded-full bg-[#005baa] px-5 text-sm font-semibold text-white transition-opacity hover:opacity-90"
                  >
                    <CreditCard className="size-4" />
                    Mở cổng thanh toán VNPay
                    <ExternalLink className="size-3.5" />
                  </a>
                ) : null}
              </>
            )}

            {isExpiredOrCancelled ? (
              <div className="flex flex-wrap gap-2.5 pt-1">
                <Link
                  href={`/account/orders/${paymentInfo.orderId}`}
                  className="inline-flex h-10 items-center justify-center rounded-full bg-[var(--sm-obsidian)] px-5 text-xs font-medium text-[#faf9f6] dark:bg-[var(--sm-gold)] dark:text-[#0b0d11]"
                >
                  Xem đơn hàng #{paymentInfo.orderId}
                </Link>
                <Link
                  href="/products"
                  className="inline-flex h-10 items-center justify-center rounded-full border border-[var(--sm-border)] px-5 text-xs font-medium text-foreground transition-colors hover:border-[var(--sm-gold)]"
                >
                  Tiếp tục mua sắm
                </Link>
              </div>
            ) : (
              <div className="flex flex-wrap items-center justify-between gap-2 rounded-2xl border border-[var(--sm-border)] bg-background/60 px-4 py-3 text-xs text-[var(--sm-muted)]">
                <span className="flex items-center gap-2">
                  <Loader2 className="size-3.5 shrink-0 animate-spin text-[var(--sm-gold)]" />
                  {paymentInfo.vietqrWebhookConfigured
                    ? "Tự động đối soát qua ngân hàng mỗi 4 giây (5–30s sau khi chuyển khoản)..."
                    : "Hệ thống tự động kiểm tra trạng thái mỗi 4 giây..."}
                </span>
                <button
                  type="button"
                  onClick={triggerReload}
                  className="shrink-0 font-semibold text-[var(--sm-gold)] hover:underline"
                >
                  Làm mới
                </button>
              </div>
            )}
          </div>

          {/* Right: Bank Transfer Details & Sandbox Confirm */}
          <div className="min-w-0 space-y-5 lg:col-span-6">
            <div className="space-y-4 rounded-3xl border border-[var(--sm-border)] bg-[var(--sm-surface)] p-6 shadow-sm">
              <h2 className="border-b border-[var(--sm-border)] pb-3 font-heading text-xl font-medium text-foreground">
                Thông tin chuyển khoản thủ công
              </h2>

              <div className="space-y-3 text-sm">
                <div className="flex items-center justify-between rounded-2xl border border-[var(--sm-border)] bg-background/60 px-4 py-3">
                  <div>
                    <p className="text-[11px] text-[var(--sm-muted)] uppercase">
                      Ngân hàng thụ hưởng
                    </p>
                    <p className="font-semibold text-foreground">
                      {formatBankLabel(paymentInfo.vietqrBankId)} —{" "}
                      {paymentInfo.vietqrAccountName}
                    </p>
                  </div>
                </div>

                <div className="flex items-center justify-between gap-2 rounded-2xl border border-[var(--sm-border)] bg-background/60 px-4 py-3">
                  <div className="min-w-0 flex-1">
                    <p className="text-[11px] text-[var(--sm-muted)] uppercase">
                      Số tài khoản
                    </p>
                    <p className="font-mono text-base font-semibold break-all text-foreground">
                      {paymentInfo.vietqrAccountNo}
                    </p>
                  </div>
                  <Button
                    type="button"
                    variant="outline"
                    size="sm"
                    onClick={() =>
                      void copyValue("số tài khoản", paymentInfo.vietqrAccountNo)
                    }
                    className="shrink-0 rounded-full"
                  >
                    <Copy className="size-3.5" />
                    Sao chép
                  </Button>
                </div>

                <div className="flex items-center justify-between gap-2 rounded-2xl border border-[var(--sm-border)] bg-background/60 px-4 py-3">
                  <div>
                    <p className="text-[11px] text-[var(--sm-muted)] uppercase">
                      Số tiền cần chuyển
                    </p>
                    <p className="sm-price text-lg font-semibold">
                      {formatVnd(paymentInfo.amount)}
                    </p>
                  </div>
                  <Button
                    type="button"
                    variant="outline"
                    size="sm"
                    onClick={() =>
                      void copyValue("số tiền", String(paymentInfo.amount))
                    }
                    className="rounded-full"
                  >
                    <Copy className="size-3.5" />
                    Sao chép
                  </Button>
                </div>

                <div className="flex items-center justify-between gap-2 rounded-2xl border border-[var(--sm-border)] bg-background/60 px-4 py-3">
                  <div className="min-w-0 flex-1">
                    <p className="text-[11px] text-[var(--sm-muted)] uppercase">
                      Nội dung chuyển khoản (bắt buộc đúng)
                    </p>
                    <p
                      data-testid="payment-transfer-content"
                      className="font-mono text-sm font-semibold break-all text-[var(--sm-gold)]"
                    >
                      {transferContent}
                    </p>
                  </div>
                  <Button
                    type="button"
                    variant="outline"
                    size="sm"
                    onClick={() =>
                      void copyValue("nội dung chuyển khoản", transferContent)
                    }
                    className="shrink-0 rounded-full"
                  >
                    <Copy className="size-3.5" />
                    Sao chép
                  </Button>
                </div>

                {!isExpiredOrCancelled ? (
                  <p className="rounded-2xl border border-[var(--sm-border)] bg-background/40 px-4 py-3 text-xs leading-relaxed text-[var(--sm-muted)]">
                    Quét mã QR hoặc chuyển khoản đúng số tiền và nội dung trên để
                    hệ thống tự động gạch nợ. Nếu lỡ nhập sai nội dung hoặc số
                    tiền, vui lòng giữ biên lai và liên hệ SIMMEN kèm mã{" "}
                    <strong className="font-mono text-foreground">
                      {paymentInfo.txnRef}
                    </strong>{" "}
                    để Admin đối soát thủ công.
                  </p>
                ) : null}
              </div>
            </div>

            {paymentInfo.sandboxConfirmEnabled && !isExpiredOrCancelled ? (
              <div className="space-y-3 rounded-3xl border border-[var(--sm-gold)]/40 bg-[var(--sm-gold-soft)]/45 p-5">
                <div className="flex items-center gap-2 text-xs font-semibold tracking-wider text-[var(--sm-gold)] uppercase">
                  <Sparkles className="size-4" />
                  Chế độ Sandbox Dev / Kiểm thử
                </div>
                <p className="text-xs leading-relaxed text-[var(--sm-muted)]">
                  Xác nhận giả lập giao dịch thanh toán thành công ngay lập tức để
                  kiểm tra luồng cập nhật đơn hàng và xuất biên lai.
                </p>
                <Button
                  type="button"
                  disabled={confirmingSandbox}
                  onClick={() => void handleSandboxConfirm()}
                  data-testid="payment-sandbox-confirm"
                  className="h-11 w-full rounded-full bg-[var(--sm-obsidian)] text-sm font-semibold text-[#faf9f6] hover:bg-[var(--sm-obsidian)]/90 dark:bg-[var(--sm-gold)] dark:text-[#0b0d11]"
                >
                  {confirmingSandbox ? (
                    <>
                      <Loader2 className="size-4 animate-spin" />
                      Đang xác nhận...
                    </>
                  ) : (
                    "Xác nhận đã thanh toán (Sandbox)"
                  )}
                </Button>
              </div>
            ) : null}
          </div>
        </div>
      )}
    </section>
  );
}
