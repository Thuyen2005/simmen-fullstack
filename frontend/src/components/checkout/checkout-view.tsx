"use client";

import { useEffect, useMemo, useRef, useState, type FormEvent } from "react";
import Link from "next/link";
import { useRouter, useSearchParams } from "next/navigation";
import {
  AlertCircle,
  AlertTriangle,
  ArrowLeft,
  Banknote,
  Check,
  CheckCircle2,
  CreditCard,
  Loader2,
  MapPin,
  Printer,
  QrCode,
  ShieldCheck,
  ShoppingBag,
  Sparkles,
  Tag,
  Truck,
  X,
} from "lucide-react";
import { toast } from "sonner";
import { Button } from "@/components/ui/button";
import { Input } from "@/components/ui/input";
import { Textarea } from "@/components/ui/textarea";
import { PrintInvoiceHeader } from "@/components/shared/print-invoice-header";
import { SimmenImage } from "@/components/shared/simmen-image";
import { useStorefront } from "@/components/providers/storefront-provider";
import { ApiClientError, apiFetch } from "@/lib/api-client";
import { FREESHIP_THRESHOLD, formatVnd } from "@/lib/format";
import { useMounted } from "@/lib/use-mounted";
import { cn } from "@/lib/utils";
import type {
  AddressDto,
  ApiResponse,
  OrderDetailDto,
  PaymentConfigDto,
  PublicVoucherDto,
  VoucherCheckDto,
} from "@/types/api";

type PaymentMethod = "COD" | "VIETQR" | "VNPAY";

const PAYMENT_OPTIONS: Array<{
  id: PaymentMethod;
  title: string;
  subtitle: string;
  badge?: string;
  icon: typeof Banknote;
}> = [
  {
    id: "COD",
    title: "Thanh toán khi nhận hàng (COD)",
    subtitle: "Kiểm tra ngoại quan kiện hàng trước khi thanh toán tiền mặt.",
    icon: Banknote,
  },
  {
    id: "VIETQR",
    title: "Chuyển khoản nhanh VietQR 24/7",
    subtitle: "Tạo mã QR động kèm nội dung chuyển khoản chuẩn xác, xác nhận nhanh.",
    badge: "Khuyên dùng",
    icon: QrCode,
  },
  {
    id: "VNPAY",
    title: "Cổng thanh toán VNPay",
    subtitle: "Hỗ trợ thẻ ATM nội địa, QR Pay, Visa / Mastercard.",
    icon: CreditCard,
  },
];

export function CheckoutView() {
  const mounted = useMounted();
  const router = useRouter();
  const searchParams = useSearchParams();
  const initialVoucher = searchParams.get("voucher") || "";

  const {
    auth,
    cart,
    loadingSession,
    cartSyncNotices,
    clearCartSyncNotices,
    refreshCart,
  } = useStorefront();

  const [addresses, setAddresses] = useState<AddressDto[]>([]);
  const [selectedAddressId, setSelectedAddressId] = useState<number | null>(null);
  const [publicVouchers, setPublicVouchers] = useState<PublicVoucherDto[]>([]);
  const [paymentConfig, setPaymentConfig] = useState<PaymentConfigDto | null>(null);

  const [receiverName, setReceiverName] = useState("");
  const [receiverPhone, setReceiverPhone] = useState("");
  const [shippingAddress, setShippingAddress] = useState("");
  const [note, setNote] = useState("");
  const [paymentMethod, setPaymentMethod] = useState<PaymentMethod>("COD");

  const [voucherInput, setVoucherInput] = useState(initialVoucher);
  const [appliedVoucher, setAppliedVoucher] = useState<VoucherCheckDto | null>(null);
  const [voucherLoading, setVoucherLoading] = useState(false);
  const [voucherError, setVoucherError] = useState<string | null>(null);

  const [fieldErrors, setFieldErrors] = useState<Record<string, string>>({});
  const [formError, setFormError] = useState<string | null>(null);
  const [submitting, setSubmitting] = useState(false);
  const [completedOrder, setCompletedOrder] = useState<OrderDetailDto | null>(null);

  const prefilledRef = useRef(false);
  const submitLockRef = useRef(false);
  const voucherLockRef = useRef(false);
  const autoAppliedVoucherRef = useRef<string | null>(null);
  const lastValidatedVoucherKeyRef = useRef<string | null>(null);

  const isAuthenticated = mounted && Boolean(auth?.authenticated && auth.user);
  const subtotal = cart?.totalAmount ?? 0;
  const computedShipping =
    subtotal === 0 ? 0 : subtotal >= FREESHIP_THRESHOLD ? 0 : 30_000;

  // Fetch saved addresses and public vouchers once authenticated
  useEffect(() => {
    if (!isAuthenticated || !auth?.user) return;
    let active = true;

    async function loadCheckoutMeta() {
      const [addrRes, voucherRes, payConfigRes] = await Promise.allSettled([
        apiFetch<ApiResponse<AddressDto[]>>("/api/v1/account/addresses", {
          method: "GET",
          cache: "no-store",
        }),
        apiFetch<ApiResponse<PublicVoucherDto[]>>("/api/v1/vouchers", {
          method: "GET",
          cache: "no-store",
        }),
        apiFetch<ApiResponse<PaymentConfigDto>>("/api/v1/payments/config", {
          method: "GET",
          cache: "no-store",
        }),
      ]);
      if (!active) return;

      if (payConfigRes.status === "fulfilled" && payConfigRes.value.data) {
        const cfg = payConfigRes.value.data;
        setPaymentConfig(cfg);
        if (!cfg.vnpayEnabled) {
          setPaymentMethod((prev) => (prev === "VNPAY" ? "VIETQR" : prev));
        }
      }

      let chosen: AddressDto | null = null;
      if (addrRes.status === "fulfilled" && Array.isArray(addrRes.value.data)) {
        const list = addrRes.value.data;
        setAddresses(list);
        chosen = list.find((a) => a.isDefault) || list[0] || null;
      }

      if (!prefilledRef.current) {
        prefilledRef.current = true;
        if (chosen) {
          setSelectedAddressId(chosen.addressId);
          setReceiverName(chosen.receiverName);
          setReceiverPhone(chosen.receiverPhone);
          setShippingAddress(chosen.addressLine);
        } else if (auth?.user) {
          setReceiverName(auth.user.fullName || "");
          setReceiverPhone(auth.user.phone || "");
          setShippingAddress(auth.user.address || "");
        }
      }

      if (
        voucherRes.status === "fulfilled" &&
        Array.isArray(voucherRes.value.data)
      ) {
        setPublicVouchers(voucherRes.value.data);
      }
    }

    void loadCheckoutMeta();
    return () => {
      active = false;
    };
  }, [auth?.user, isAuthenticated]);

  useEffect(() => {
    const code = initialVoucher.trim().toUpperCase();
    if (!isAuthenticated || loadingSession || subtotal <= 0 || !code) return;
    if (autoAppliedVoucherRef.current === code) return;

    let active = true;

    async function autoValidateVoucher() {
      try {
        const wrapped = await apiFetch<ApiResponse<VoucherCheckDto>>(
          `/api/v1/vouchers/validate?code=${encodeURIComponent(code)}&subtotal=${subtotal}`,
          { method: "GET", cache: "no-store" }
        );
        if (!active) return;
        autoAppliedVoucherRef.current = code;
        const res = wrapped.data;
        if (res.valid) {
          lastValidatedVoucherKeyRef.current = `${res.code}:${subtotal}`;
          setAppliedVoucher(res);
          setVoucherInput(res.code);
          setVoucherError(null);
          toast.success(
            `Đã tự động áp dụng mã ${res.code} (-${formatVnd(res.discountAmount)})`
          );
        } else {
          lastValidatedVoucherKeyRef.current = null;
          setAppliedVoucher(null);
          setVoucherError(
            res.message || "Mã giảm giá chưa đủ điều kiện áp dụng cho đơn hàng hiện tại."
          );
        }
      } catch (err) {
        if (!active) return;
        autoAppliedVoucherRef.current = code;
        lastValidatedVoucherKeyRef.current = null;
        setVoucherError(
          err instanceof ApiClientError
            ? err.message
            : "Không thể tự động kiểm tra mã giảm giá."
        );
      }
    }

    void autoValidateVoucher();
    return () => {
      active = false;
    };
  }, [initialVoucher, isAuthenticated, loadingSession, subtotal]);

  useEffect(() => {
    if (!isAuthenticated || !appliedVoucher?.valid || subtotal <= 0) return;
    const code = appliedVoucher.code;
    const validationKey = `${code}:${subtotal}`;
    if (lastValidatedVoucherKeyRef.current === validationKey) return;

    let active = true;
    async function revalidateVoucher() {
      try {
        const wrapped = await apiFetch<ApiResponse<VoucherCheckDto>>(
          `/api/v1/vouchers/validate?code=${encodeURIComponent(code)}&subtotal=${subtotal}`,
          { method: "GET", cache: "no-store" }
        );
        if (!active) return;
        const res = wrapped.data;
        if (res.valid) {
          lastValidatedVoucherKeyRef.current = `${res.code}:${subtotal}`;
          setAppliedVoucher(res);
          setVoucherError(null);
        } else {
          lastValidatedVoucherKeyRef.current = null;
          setAppliedVoucher(null);
          const msg =
            res.message ||
            "Mã giảm giá không còn đủ điều kiện với giá trị giỏ hàng mới.";
          setVoucherError(msg);
          toast.warning(msg);
        }
      } catch (err) {
        if (!active) return;
        setVoucherError(
          err instanceof ApiClientError
            ? err.message
            : "Không thể kiểm tra lại điều kiện mã giảm giá."
        );
      }
    }

    void revalidateVoucher();
    return () => {
      active = false;
    };
  }, [appliedVoucher?.code, appliedVoucher?.valid, isAuthenticated, subtotal]);

  const effectiveDiscount = useMemo(() => {
    if (!appliedVoucher?.valid) return 0;
    return Math.min(appliedVoucher.discountAmount, subtotal);
  }, [appliedVoucher, subtotal]);

  const effectiveShipping = appliedVoucher?.valid
    ? appliedVoucher.shippingFee
    : computedShipping;

  const finalTotal = Math.max(0, subtotal - effectiveDiscount + effectiveShipping);

  async function applyVoucherCode(codeToTest: string) {
    if (voucherLockRef.current || voucherLoading) return;
    const clean = codeToTest.trim().toUpperCase();
    if (!clean) {
      setAppliedVoucher(null);
      setVoucherError("Vui lòng nhập mã Voucher.");
      return;
    }
    voucherLockRef.current = true;
    setVoucherLoading(true);
    setVoucherError(null);
    try {
      const wrapped = await apiFetch<ApiResponse<VoucherCheckDto>>(
        `/api/v1/vouchers/validate?code=${encodeURIComponent(clean)}&subtotal=${subtotal}`,
        { method: "GET", cache: "no-store" }
      );
      const res = wrapped.data;
      if (res.valid) {
        lastValidatedVoucherKeyRef.current = `${res.code}:${subtotal}`;
        setAppliedVoucher(res);
        setVoucherInput(res.code);
        toast.success(`Đã áp dụng mã ${res.code} (-${formatVnd(res.discountAmount)})`);
      } else {
        lastValidatedVoucherKeyRef.current = null;
        setAppliedVoucher(null);
        setVoucherError(res.message || "Mã giảm giá chưa đủ điều kiện áp dụng.");
      }
    } catch (err) {
      lastValidatedVoucherKeyRef.current = null;
      setAppliedVoucher(null);
      setVoucherError(
        err instanceof ApiClientError
          ? err.message
          : "Không thể kiểm tra mã giảm giá lúc này."
      );
    } finally {
      voucherLockRef.current = false;
      setVoucherLoading(false);
    }
  }

  function handleSelectAddress(addr: AddressDto) {
    setSelectedAddressId(addr.addressId);
    setReceiverName(addr.receiverName);
    setReceiverPhone(addr.receiverPhone);
    setShippingAddress(addr.addressLine);
    setFieldErrors((prev) => {
      const next = { ...prev };
      delete next.receiverName;
      delete next.receiverPhone;
      delete next.shippingAddress;
      return next;
    });
  }

  async function handleSubmitOrder(e: FormEvent<HTMLFormElement>) {
    e.preventDefault();
    if (
      typeof document !== "undefined" &&
      document.activeElement?.getAttribute("data-testid") ===
        "checkout-voucher-input"
    ) {
      return;
    }
    if (submitLockRef.current || submitting) return;

    const errs: Record<string, string> = {};
    if (!receiverName.trim()) {
      errs.receiverName = "Vui lòng nhập họ tên người nhận.";
    }
    if (!/^0\d{8,10}$/.test(receiverPhone.trim())) {
      errs.receiverPhone =
        "Số điện thoại phải bắt đầu bằng 0 và gồm 9–11 chữ số.";
    }
    if (!shippingAddress.trim()) {
      errs.shippingAddress = "Vui lòng nhập địa chỉ giao hàng chi tiết.";
    }

    if (Object.keys(errs).length > 0) {
      setFieldErrors(errs);
      setFormError("Vui lòng kiểm tra lại thông tin giao hàng trước khi đặt.");
      return;
    }

    submitLockRef.current = true;
    setSubmitting(true);
    setFieldErrors({});
    setFormError(null);

    try {
      const res = await apiFetch<ApiResponse<OrderDetailDto>>("/api/v1/orders", {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({
          receiverName: receiverName.trim(),
          receiverPhone: receiverPhone.trim(),
          shippingAddress: shippingAddress.trim(),
          note: note.trim() || undefined,
          voucherCode: appliedVoucher?.valid ? appliedVoucher.code : undefined,
          paymentMethod,
        }),
      });

      clearCartSyncNotices();
      await refreshCart();
      toast.success(`Đặt đơn hàng #${res.data.orderId} thành công!`);
      if (paymentMethod === "VIETQR" || paymentMethod === "VNPAY") {
        router.push(`/payment/${res.data.orderId}`);
        return;
      }
      setCompletedOrder(res.data);
      window.scrollTo({ top: 0, behavior: "smooth" });
    } catch (err) {
      if (err instanceof ApiClientError) {
        setFormError(err.message);
        if (err.fieldErrors) setFieldErrors(err.fieldErrors);
        if (err.code === "OUT_OF_STOCK" || err.code === "EMPTY_CART") {
          await refreshCart();
        }
      } else {
        setFormError("Không thể hoàn tất đơn hàng lúc này. Vui lòng thử lại.");
      }
    } finally {
      submitLockRef.current = false;
      setSubmitting(false);
    }
  }

  const activeStep = completedOrder ? 3 : 2;

  return (
    <section className="mx-auto max-w-6xl px-4 py-8 sm:px-6 lg:py-12">
      {/* Header + 3-Step Stepper */}
      <div
        data-no-print="true"
        className="mb-8 flex flex-col gap-5 border-b border-[var(--sm-border)] pb-6 md:flex-row md:items-end md:justify-between"
      >
        <div className="space-y-1.5">
          <p className="text-xs font-semibold tracking-[0.22em] text-[var(--sm-gold)] uppercase">
            SIMMEN Checkout
          </p>
          <h1 className="font-heading text-2xl font-medium tracking-tight text-foreground sm:text-3xl">
            {completedOrder ? "Xác nhận đơn hàng" : "Thông tin giao hàng & Thanh toán"}
          </h1>
        </div>

        <ol className="flex flex-wrap items-center gap-x-2 gap-y-2 text-xs font-medium sm:gap-3">
          <li className="flex items-center gap-1.5 text-emerald-600 dark:text-emerald-400">
            <span className="flex size-6 items-center justify-center rounded-full bg-emerald-500/15">
              <Check className="size-3.5" />
            </span>
            <Link href="/cart" className="hover:underline">
              Giỏ hàng
            </Link>
          </li>
          <span className="hidden h-px w-5 bg-[var(--sm-border)] sm:block" />
          <li
            className={cn(
              "flex items-center gap-1.5",
              activeStep === 2
                ? "text-foreground"
                : "text-emerald-600 dark:text-emerald-400"
            )}
          >
            <span
              className={cn(
                "sm-tabular flex size-6 items-center justify-center rounded-full text-[11px] font-semibold",
                activeStep === 2
                  ? "bg-[var(--sm-gold)] text-[#0b0d11]"
                  : "bg-emerald-500/15"
              )}
            >
              {activeStep > 2 ? <Check className="size-3.5" /> : "2"}
            </span>
            <span>Thông tin & Thanh toán</span>
          </li>
          <span className="hidden h-px w-5 bg-[var(--sm-border)] sm:block" />
          <li
            className={cn(
              "flex items-center gap-1.5",
              activeStep === 3 ? "text-foreground" : "text-[var(--sm-muted)]"
            )}
          >
            <span
              className={cn(
                "sm-tabular flex size-6 items-center justify-center rounded-full text-[11px] font-semibold",
                activeStep === 3
                  ? "bg-[var(--sm-gold)] text-[#0b0d11]"
                  : "border border-[var(--sm-border)]"
              )}
            >
              3
            </span>
            <span>Hoàn tất</span>
          </li>
        </ol>
      </div>

      {/* Loading skeleton */}
      {!mounted || loadingSession ? (
        <div className="grid gap-6 lg:grid-cols-12">
          <div className="space-y-4 lg:col-span-7">
            <div className="h-52 animate-pulse rounded-3xl bg-muted" />
            <div className="h-44 animate-pulse rounded-3xl bg-muted" />
          </div>
          <div className="h-72 animate-pulse rounded-3xl bg-muted lg:col-span-5" />
        </div>
      ) : completedOrder ? (
        /* Step 3: Order Confirmation Card */
        <div
          data-print-card="true"
          data-testid="checkout-complete"
          className="mx-auto max-w-3xl space-y-6 rounded-3xl border border-[var(--sm-border)] bg-[var(--sm-surface)] p-6 shadow-sm sm:p-10"
        >
          <PrintInvoiceHeader
            subtitle="Phiếu xác nhận đặt hàng"
            primaryMeta={`Đơn hàng #${completedOrder.orderId}`}
            secondaryMeta={`${completedOrder.paymentMethod} • ${completedOrder.paymentStatusLabel}`}
          />
          <div className="flex flex-wrap items-start justify-between gap-4 border-b border-[var(--sm-border)] pb-6">
            <div className="flex items-start gap-3">
              <div className="flex size-11 shrink-0 items-center justify-center rounded-full bg-emerald-500/15 text-emerald-600 dark:text-emerald-400">
                <CheckCircle2 className="size-6" />
              </div>
              <div>
                <p className="text-xs font-semibold tracking-[0.2em] text-[var(--sm-gold)] uppercase">
                  Đơn hàng #{completedOrder.orderId}
                </p>
                <h2 className="mt-1 font-heading text-2xl font-medium text-foreground">
                  Cảm ơn bạn đã đặt hàng tại SIMMEN
                </h2>
                <p className="mt-1 text-sm text-[var(--sm-muted)]">
                  Trạng thái:{" "}
                  <span className="font-medium text-foreground">
                    {completedOrder.statusLabel}
                  </span>{" "}
                  • {completedOrder.paymentStatusLabel}
                </p>
              </div>
            </div>
            <Button
              type="button"
              variant="outline"
              onClick={() => window.print()}
              data-no-print="true"
              className="rounded-full"
            >
              <Printer className="size-4" />
              In tóm tắt đơn
            </Button>
          </div>

          <div className="grid gap-4 rounded-2xl border border-[var(--sm-border)] bg-background/60 p-4 text-sm sm:grid-cols-2">
            <div>
              <p className="text-xs font-semibold tracking-wider text-[var(--sm-muted)] uppercase">
                Người nhận
              </p>
              <p className="mt-1 font-medium text-foreground">
                {completedOrder.receiverName}
              </p>
              <p className="text-[var(--sm-muted)]">{completedOrder.receiverPhone}</p>
            </div>
            <div>
              <p className="text-xs font-semibold tracking-wider text-[var(--sm-muted)] uppercase">
                Địa chỉ giao hàng
              </p>
              <p className="mt-1 text-foreground">
                {completedOrder.shippingAddress}
              </p>
            </div>
          </div>

          <div className="divide-y divide-[var(--sm-border)] rounded-2xl border border-[var(--sm-border)]">
            {completedOrder.items.map((item) => (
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
                    {item.colorName ? ` • ${item.colorName}` : ""} • SL:{" "}
                    {item.quantity}
                  </p>
                </div>
                <span className="sm-price shrink-0 font-medium">
                  {formatVnd(item.subTotal)}
                </span>
              </div>
            ))}
          </div>

          <div className="space-y-2 rounded-2xl border border-[var(--sm-border)] bg-background/60 p-4 text-sm">
            <div className="flex justify-between text-[var(--sm-muted)]">
              <span>Tạm tính</span>
              <span className="sm-tabular">{formatVnd(completedOrder.subtotalAmount)}</span>
            </div>
            <div className="flex justify-between text-[var(--sm-muted)]">
              <span>Phí vận chuyển</span>
              <span className="sm-tabular">
                {completedOrder.shippingFee === 0
                  ? "Miễn phí"
                  : formatVnd(completedOrder.shippingFee)}
              </span>
            </div>
            {completedOrder.discountAmount > 0 ? (
              <div className="flex justify-between text-emerald-600 dark:text-emerald-400">
                <span>
                  Giảm giá{" "}
                  {completedOrder.voucherCode
                    ? `(${completedOrder.voucherCode})`
                    : ""}
                </span>
                <span className="sm-tabular">
                  -{formatVnd(completedOrder.discountAmount)}
                </span>
              </div>
            ) : null}
            <div className="flex justify-between border-t border-[var(--sm-border)] pt-2 text-base font-semibold text-foreground">
              <span>Tổng thanh toán</span>
              <span className="sm-price">{formatVnd(completedOrder.totalAmount)}</span>
            </div>
          </div>

          <div data-no-print="true" className="flex flex-wrap gap-3 pt-2">
            <Link
              href={`/account/orders/${completedOrder.orderId}`}
              className="inline-flex h-10 items-center justify-center rounded-full bg-[var(--sm-obsidian)] px-5 text-sm font-medium text-[#faf9f6] transition-opacity hover:opacity-90 dark:bg-[var(--sm-gold)] dark:text-[#0b0d11]"
            >
              Xem chi tiết đơn hàng
            </Link>
            <Link
              href={`/track-order?orderId=${completedOrder.orderId}`}
              className="inline-flex h-10 items-center justify-center rounded-full border border-[var(--sm-border)] px-5 text-sm font-medium text-foreground transition-colors hover:border-[var(--sm-gold)]"
            >
              Theo dõi đơn hàng #{completedOrder.orderId}
            </Link>
            <Link
              href="/products"
              className="inline-flex h-10 items-center justify-center rounded-full border border-[var(--sm-border)] px-5 text-sm font-medium text-foreground transition-colors hover:border-[var(--sm-gold)]"
            >
              Tiếp tục mua sắm
            </Link>
          </div>
        </div>
      ) : !isAuthenticated ? (
        /* Unauthenticated Guard */
        <div className="mx-auto max-w-lg rounded-3xl border border-[var(--sm-border)] bg-[var(--sm-surface)] p-8 text-center shadow-sm">
          <ShieldCheck className="mx-auto size-10 text-[var(--sm-gold)]" strokeWidth={1.5} />
          <h2 className="mt-4 font-heading text-2xl font-medium text-foreground">
            Đăng nhập để hoàn tất đặt hàng
          </h2>
          <p className="mt-2 text-sm leading-relaxed text-[var(--sm-muted)]">
            Sản phẩm trong giỏ hàng hiện tại của bạn sẽ được giữ nguyên sau khi
            đăng nhập.
          </p>
          <div className="mt-6 flex flex-wrap justify-center gap-3">
            <Link
              href="/login?next=/checkout"
              className="inline-flex h-10 items-center justify-center rounded-full bg-[var(--sm-obsidian)] px-6 text-sm font-medium text-[#faf9f6] dark:bg-[var(--sm-gold)] dark:text-[#0b0d11]"
            >
              Đăng nhập ngay
            </Link>
            <Link
              href="/register?next=/checkout"
              className="inline-flex h-10 items-center justify-center rounded-full border border-[var(--sm-border)] px-6 text-sm font-medium text-foreground hover:border-[var(--sm-gold)]"
            >
              Tạo tài khoản
            </Link>
          </div>
        </div>
      ) : !cart || cart.items.length === 0 ? (
        /* Empty Cart State */
        <div className="mx-auto max-w-lg rounded-3xl border border-[var(--sm-border)] bg-[var(--sm-surface)] p-8 text-center shadow-sm">
          <ShoppingBag className="mx-auto size-10 text-[var(--sm-muted)]" strokeWidth={1.5} />
          <h2 className="mt-4 font-heading text-2xl font-medium text-foreground">
            Giỏ hàng của bạn đang trống
          </h2>
          <p className="mt-2 text-sm text-[var(--sm-muted)]">
            Hãy lựa chọn trang phục phù hợp trước khi tiến hành thanh toán.
          </p>
          <Link
            href="/products"
            className="mt-6 inline-flex h-10 items-center justify-center rounded-full bg-[var(--sm-obsidian)] px-6 text-sm font-medium text-[#faf9f6] dark:bg-[var(--sm-gold)] dark:text-[#0b0d11]"
          >
            Khám phá sản phẩm
          </Link>
        </div>
      ) : (
        /* Step 2: Shipping, Voucher & Payment Form */
        <form onSubmit={handleSubmitOrder} noValidate className="grid gap-8 lg:grid-cols-12">
          <div className="min-w-0 space-y-6 lg:col-span-7">
            {cartSyncNotices.length > 0 ? (
              <div
                role="status"
                className="flex items-start gap-3 rounded-2xl border border-amber-500/40 bg-amber-500/10 p-4 text-sm text-amber-800 dark:text-amber-300"
              >
                <AlertTriangle className="mt-0.5 size-5 shrink-0" />
                <div className="space-y-1">
                  <p className="font-semibold">Tồn kho vừa được cập nhật</p>
                  <ul className="list-disc pl-4 text-xs">
                    {cartSyncNotices.map((msg) => (
                      <li key={msg}>{msg}</li>
                    ))}
                  </ul>
                </div>
              </div>
            ) : null}

            {formError ? (
              <div
                role="alert"
                data-testid="checkout-error"
                className="flex items-start gap-2.5 rounded-2xl border border-destructive/30 bg-destructive/10 px-4 py-3 text-sm text-destructive"
              >
                <AlertCircle className="mt-0.5 size-4 shrink-0" />
                <span>{formError}</span>
              </div>
            ) : null}

            {/* Saved Addresses Quick Selector */}
            {addresses.length > 0 ? (
              <div className="rounded-3xl border border-[var(--sm-border)] bg-[var(--sm-surface)] p-5 sm:p-6">
                <div className="mb-3 flex items-center gap-2">
                  <MapPin className="size-4 text-[var(--sm-gold)]" />
                  <h2 className="text-sm font-semibold tracking-wide text-foreground">
                    Chọn nhanh từ sổ địa chỉ đã lưu
                  </h2>
                </div>
                <div className="grid gap-2.5 sm:grid-cols-2">
                  {addresses.map((addr) => {
                    const active = selectedAddressId === addr.addressId;
                    return (
                      <button
                        key={addr.addressId}
                        type="button"
                        onClick={() => handleSelectAddress(addr)}
                        className={cn(
                          "rounded-2xl border p-3.5 text-left transition-colors",
                          active
                            ? "border-[var(--sm-gold)] bg-[var(--sm-gold-soft)]/50"
                            : "border-[var(--sm-border)] hover:border-[var(--sm-gold)]/50"
                        )}
                      >
                        <div className="flex items-center justify-between gap-2">
                          <span className="text-xs font-semibold text-foreground">
                            {addr.label}
                          </span>
                          {addr.isDefault ? (
                            <span className="rounded-full bg-[var(--sm-gold)]/20 px-2 py-0.5 text-[10px] font-semibold text-[var(--sm-gold)]">
                              Mặc định
                            </span>
                          ) : null}
                        </div>
                        <p className="mt-1 truncate text-xs font-medium text-foreground">
                          {addr.receiverName} • {addr.receiverPhone}
                        </p>
                        <p className="mt-0.5 line-clamp-1 text-[11px] text-[var(--sm-muted)]">
                          {addr.addressLine}
                        </p>
                      </button>
                    );
                  })}
                </div>
              </div>
            ) : null}

            {/* Shipping Details */}
            <div className="space-y-4 rounded-3xl border border-[var(--sm-border)] bg-[var(--sm-surface)] p-5 sm:p-6">
              <div className="flex items-center justify-between border-b border-[var(--sm-border)] pb-3">
                <h2 className="font-heading text-xl font-medium text-foreground">
                  1. Thông tin nhận hàng
                </h2>
                <Link
                  href="/cart"
                  className="group inline-flex items-center gap-1.5 text-xs font-medium text-[var(--sm-muted)] transition-colors hover:text-[var(--sm-gold)]"
                >
                  <ArrowLeft
                    className="size-3.5 transition-transform duration-200 group-hover:-translate-x-0.5"
                    strokeWidth={1.6}
                  />
                  Sửa giỏ hàng
                </Link>
              </div>

              <div className="grid gap-4 sm:grid-cols-2">
                <div className="space-y-1.5">
                  <label
                    htmlFor="ck-name"
                    className="block text-xs font-semibold tracking-wider text-foreground uppercase"
                  >
                    Họ tên người nhận *
                  </label>
                  <Input
                    id="ck-name"
                    value={receiverName}
                    onChange={(e) => setReceiverName(e.target.value)}
                    placeholder="Nguyễn Văn An"
                    aria-invalid={Boolean(fieldErrors.receiverName)}
                    className="h-11 rounded-xl"
                  />
                  {fieldErrors.receiverName ? (
                    <p className="text-xs text-destructive">
                      {fieldErrors.receiverName}
                    </p>
                  ) : null}
                </div>

                <div className="space-y-1.5">
                  <label
                    htmlFor="ck-phone"
                    className="block text-xs font-semibold tracking-wider text-foreground uppercase"
                  >
                    Số điện thoại *
                  </label>
                  <Input
                    id="ck-phone"
                    type="tel"
                    value={receiverPhone}
                    onChange={(e) => setReceiverPhone(e.target.value)}
                    placeholder="0901234567"
                    aria-invalid={Boolean(fieldErrors.receiverPhone)}
                    className="h-11 rounded-xl"
                  />
                  {fieldErrors.receiverPhone ? (
                    <p className="text-xs text-destructive">
                      {fieldErrors.receiverPhone}
                    </p>
                  ) : null}
                </div>
              </div>

              <div className="space-y-1.5">
                <label
                  htmlFor="ck-address"
                  className="block text-xs font-semibold tracking-wider text-foreground uppercase"
                >
                  Địa chỉ giao hàng chi tiết *
                </label>
                <Input
                  id="ck-address"
                  value={shippingAddress}
                  onChange={(e) => setShippingAddress(e.target.value)}
                  placeholder="Số nhà, tên đường, phường/xã, quận/huyện, tỉnh/thành phố"
                  aria-invalid={Boolean(fieldErrors.shippingAddress)}
                  className="h-11 rounded-xl"
                />
                {fieldErrors.shippingAddress ? (
                  <p className="text-xs text-destructive">
                    {fieldErrors.shippingAddress}
                  </p>
                ) : null}
              </div>

              <div className="space-y-1.5">
                <label
                  htmlFor="ck-note"
                  className="block text-xs font-semibold tracking-wider text-foreground uppercase"
                >
                  Ghi chú cho bưu tá (không bắt buộc)
                </label>
                <Textarea
                  id="ck-note"
                  rows={2}
                  value={note}
                  onChange={(e) => setNote(e.target.value)}
                  placeholder="Ví dụ: Giao giờ hành chính, gọi trước khi đến..."
                  className="rounded-xl"
                />
              </div>
            </div>

            {/* Payment Method */}
            <div className="space-y-4 rounded-3xl border border-[var(--sm-border)] bg-[var(--sm-surface)] p-5 sm:p-6">
              <h2 className="border-b border-[var(--sm-border)] pb-3 font-heading text-xl font-medium text-foreground">
                2. Phương thức thanh toán
              </h2>

              <div className="space-y-3" role="radiogroup" aria-label="Phương thức thanh toán">
                {PAYMENT_OPTIONS.filter(
                  (option) =>
                    option.id !== "VNPAY" ||
                    !paymentConfig ||
                    paymentConfig.vnpayEnabled
                ).map((option) => {
                  const Icon = option.icon;
                  const selected = paymentMethod === option.id;
                  const subtitle =
                    option.id === "VIETQR" && paymentConfig?.vietqrWebhookConfigured
                      ? "Quét mã MB Bank, tự động đối soát và xác nhận đơn trong 5–30 giây."
                      : option.subtitle;
                  return (
                    <label
                      key={option.id}
                      data-testid={`payment-method-${option.id}`}
                      className={cn(
                        "flex cursor-pointer items-start gap-3.5 rounded-2xl border p-4 transition-colors",
                        selected
                          ? "border-[var(--sm-gold)] bg-[var(--sm-gold-soft)]/45"
                          : "border-[var(--sm-border)] hover:border-[var(--sm-gold)]/50"
                      )}
                    >
                      <input
                        type="radio"
                        name="paymentMethod"
                        value={option.id}
                        checked={selected}
                        onChange={() => setPaymentMethod(option.id)}
                        className="mt-1 accent-[var(--sm-gold)]"
                      />
                      <div className="flex size-9 shrink-0 items-center justify-center rounded-xl border border-[var(--sm-border)] bg-background text-[var(--sm-gold)]">
                        <Icon className="size-4" strokeWidth={1.7} />
                      </div>
                      <div className="min-w-0 flex-1">
                        <div className="flex flex-wrap items-center gap-2">
                          <span className="text-sm font-semibold text-foreground">
                            {option.title}
                          </span>
                          {option.badge ? (
                            <span className="rounded-full bg-[var(--sm-gold)]/20 px-2 py-0.5 text-[10px] font-semibold text-[var(--sm-gold)]">
                              {option.badge}
                            </span>
                          ) : null}
                        </div>
                        <p className="mt-0.5 text-xs leading-relaxed text-[var(--sm-muted)]">
                          {subtitle}
                        </p>
                      </div>
                    </label>
                  );
                })}
              </div>
            </div>
          </div>

          {/* Right Order Summary + Voucher */}
          <aside className="min-w-0 lg:col-span-5">
            <div className="sticky top-24 space-y-5 rounded-3xl border border-[var(--sm-border)] bg-[var(--sm-surface)] p-5 shadow-sm sm:p-6">
              <div className="flex items-center justify-between border-b border-[var(--sm-border)] pb-3">
                <h2 className="font-heading text-xl font-medium text-foreground">
                  Tóm tắt đơn hàng ({cart.totalItems})
                </h2>
                {subtotal >= FREESHIP_THRESHOLD ? (
                  <span className="inline-flex items-center gap-1 rounded-full bg-emerald-500/15 px-2.5 py-0.5 text-[11px] font-semibold text-emerald-700 dark:text-emerald-300">
                    <Truck className="size-3" />
                    Freeship
                  </span>
                ) : null}
              </div>

              {/* Cart Items */}
              <div className="max-h-64 space-y-3 overflow-y-auto pr-1">
                {cart.items.map((item) => (
                  <div key={item.key} className="flex items-center gap-3">
                    <div className="relative size-14 shrink-0 overflow-hidden rounded-xl border border-[var(--sm-border)] bg-muted">
                      <SimmenImage
                        src={item.image}
                        alt={item.productName}
                        fill
                        sizes="56px"
                        className="object-cover"
                      />
                    </div>
                    <div className="min-w-0 flex-1">
                      <p className="truncate text-sm font-medium text-foreground">
                        {item.productName}
                      </p>
                      <p className="text-xs text-[var(--sm-muted)]">
                        Size {item.size}
                        {item.colorName ? ` • ${item.colorName}` : ""} ×{" "}
                        {item.quantity}
                      </p>
                    </div>
                    <span className="sm-price shrink-0 text-sm font-medium">
                      {formatVnd(item.subTotal)}
                    </span>
                  </div>
                ))}
              </div>

              {/* Voucher Input & Quick Chips */}
              <div className="space-y-2.5 border-t border-[var(--sm-border)] pt-4">
                <div className="flex items-center justify-between text-xs font-semibold tracking-wider text-foreground uppercase">
                  <span className="flex items-center gap-1.5">
                    <Tag className="size-3.5 text-[var(--sm-gold)]" />
                    Mã giảm giá Voucher
                  </span>
                  <Link
                    href="/vouchers"
                    className="text-[11px] font-medium text-[var(--sm-gold)] normal-case hover:underline"
                  >
                    Xem kho mã
                  </Link>
                </div>

                <div className="flex gap-2">
                  <Input
                    form="checkout-voucher-standalone"
                    value={voucherInput}
                    onChange={(e) => setVoucherInput(e.target.value.toUpperCase())}
                    onKeyDown={(e) => {
                      if (e.key === "Enter") {
                        e.preventDefault();
                        e.stopPropagation();
                        void applyVoucherCode(voucherInput);
                      }
                    }}
                    placeholder="Nhập mã (VD: SIMMEN10)"
                    data-testid="checkout-voucher-input"
                    className="h-10 rounded-xl font-mono text-xs uppercase"
                  />
                  <Button
                    type="button"
                    variant="outline"
                    disabled={voucherLoading}
                    onClick={() => void applyVoucherCode(voucherInput)}
                    data-testid="checkout-voucher-apply"
                    className="h-10 shrink-0 rounded-xl px-4"
                  >
                    {voucherLoading ? (
                      <Loader2 className="size-4 animate-spin" />
                    ) : (
                      "Áp dụng"
                    )}
                  </Button>
                </div>

                {appliedVoucher?.valid ? (
                  <div className="flex items-center justify-between rounded-xl border border-emerald-500/30 bg-emerald-500/10 px-3 py-2 text-xs text-emerald-700 dark:text-emerald-300">
                    <span className="font-medium">
                      Đã áp dụng <strong>{appliedVoucher.code}</strong> (-
                      {formatVnd(effectiveDiscount)})
                    </span>
                    <button
                      type="button"
                      onClick={() => {
                        setAppliedVoucher(null);
                        setVoucherInput("");
                        setVoucherError(null);
                        lastValidatedVoucherKeyRef.current = null;
                      }}
                      aria-label="Gỡ mã giảm giá"
                      className="rounded p-0.5 hover:bg-emerald-500/20"
                    >
                      <X className="size-3.5" />
                    </button>
                  </div>
                ) : null}

                {voucherError ? (
                  <p className="text-xs text-destructive">{voucherError}</p>
                ) : null}

                {publicVouchers.length > 0 && !appliedVoucher?.valid ? (
                  <div className="flex flex-wrap gap-1.5 pt-1">
                    {publicVouchers.slice(0, 3).map((v) => (
                      <button
                        key={v.voucherId}
                        type="button"
                        onClick={() => {
                          setVoucherInput(v.code);
                          void applyVoucherCode(v.code);
                        }}
                        className="inline-flex items-center gap-1 rounded-full border border-[var(--sm-border)] bg-background px-2.5 py-1 text-[11px] font-medium text-foreground transition-colors hover:border-[var(--sm-gold)] hover:text-[var(--sm-gold)]"
                      >
                        <Sparkles className="size-3 text-[var(--sm-gold)]" />
                        {v.code}
                      </button>
                    ))}
                  </div>
                ) : null}
              </div>

              {/* Totals Breakdown */}
              <div className="space-y-2 border-t border-[var(--sm-border)] pt-4 text-sm">
                <div className="flex justify-between text-[var(--sm-muted)]">
                  <span>Tạm tính</span>
                  <span className="sm-tabular">{formatVnd(subtotal)}</span>
                </div>
                <div className="flex justify-between text-[var(--sm-muted)]">
                  <span>Phí vận chuyển</span>
                  <span className="sm-tabular">
                    {effectiveShipping === 0
                      ? "Miễn phí"
                      : formatVnd(effectiveShipping)}
                  </span>
                </div>
                {effectiveDiscount > 0 ? (
                  <div className="flex justify-between text-emerald-600 dark:text-emerald-400">
                    <span>Giảm giá Voucher</span>
                    <span className="sm-tabular">
                      -{formatVnd(effectiveDiscount)}
                    </span>
                  </div>
                ) : null}
                <div className="flex items-baseline justify-between border-t border-[var(--sm-border)] pt-3">
                  <span className="font-semibold text-foreground">
                    Tổng cộng
                  </span>
                  <span
                    data-testid="checkout-final-total"
                    className="sm-price text-xl font-semibold"
                  >
                    {formatVnd(finalTotal)}
                  </span>
                </div>
              </div>

              <Button
                type="submit"
                disabled={submitting}
                data-testid="checkout-submit"
                className="h-12 w-full rounded-full bg-[var(--sm-obsidian)] text-sm font-semibold text-[#faf9f6] hover:bg-[var(--sm-obsidian)]/90 dark:bg-[var(--sm-gold)] dark:text-[#0b0d11] dark:hover:bg-[var(--sm-gold)]/90"
              >
                {submitting ? (
                  <>
                    <Loader2 className="size-4 animate-spin" />
                    Đang xử lý đơn hàng...
                  </>
                ) : (
                  `Hoàn tất đặt hàng • ${formatVnd(finalTotal)}`
                )}
              </Button>
            </div>
          </aside>
        </form>
      )}
    </section>
  );
}
