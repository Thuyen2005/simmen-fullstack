"use client";

import { useEffect, useState } from "react";
import Link from "next/link";
import { useSearchParams } from "next/navigation";
import { AlertCircle, CheckCircle2, Loader2, RotateCcw, XCircle } from "lucide-react";
import { Button } from "@/components/ui/button";
import { apiFetch, ApiClientError } from "@/lib/api-client";
import type { ApiResponse, VnpayVerifyDto } from "@/types/api";

export function VnpayReturnView() {
  const searchParams = useSearchParams();
  const queryString = searchParams.toString();

  const [result, setResult] = useState<VnpayVerifyDto | null>(null);
  const [errorMsg, setErrorMsg] = useState<string | null>(null);
  const [loading, setLoading] = useState(true);
  const [retryTick, setRetryTick] = useState(0);

  useEffect(() => {
    let active = true;

    async function verify() {
      if (!queryString) {
        setErrorMsg("Thiếu tham số xác thực trả về từ cổng VNPay.");
        setLoading(false);
        return;
      }
      try {
        const res = await apiFetch<ApiResponse<VnpayVerifyDto>>(
          `/api/v1/payments/vnpay-verify?${queryString}`,
          { method: "GET", cache: "no-store" }
        );
        if (!active) return;
        setResult(res.data);
      } catch (err) {
        if (!active) return;
        setErrorMsg(
          err instanceof ApiClientError
            ? err.message
            : "Không thể xác minh chữ ký giao dịch VNPay."
        );
      } finally {
        if (active) setLoading(false);
      }
    }

    void verify();
    return () => {
      active = false;
    };
  }, [queryString, retryTick]);

  if (loading) {
    return (
      <div className="mx-auto max-w-lg rounded-3xl border border-[var(--sm-border)] bg-[var(--sm-surface)] p-10 text-center">
        <Loader2 className="mx-auto size-10 animate-spin text-[var(--sm-gold)]" />
        <h1 className="mt-4 font-heading text-2xl font-medium text-foreground">
          Đang xác minh giao dịch VNPay...
        </h1>
        <p className="mt-2 text-sm text-[var(--sm-muted)]">
          Vui lòng không đóng trình duyệt trong giây lát.
        </p>
      </div>
    );
  }

  if (errorMsg || !result) {
    return (
      <div className="mx-auto max-w-lg space-y-5 rounded-3xl border border-destructive/30 bg-[var(--sm-surface)] p-8 text-center">
        <AlertCircle className="mx-auto size-11 text-destructive" />
        <h1 className="font-heading text-2xl font-medium text-foreground">
          Không thể xác nhận thanh toán
        </h1>
        <p className="text-sm leading-relaxed text-[var(--sm-muted)]">
          {errorMsg || "Giao dịch chưa được xác thực hợp lệ từ VNPay."}
        </p>
        <div className="flex flex-wrap justify-center gap-3 pt-2">
          {queryString ? (
            <Button
              type="button"
              variant="outline"
              data-testid="vnpay-verify-retry"
              onClick={() => {
                setLoading(true);
                setErrorMsg(null);
                setRetryTick((t) => t + 1);
              }}
              className="h-10 rounded-full px-5"
            >
              <RotateCcw className="size-4" />
              Thử xác minh lại
            </Button>
          ) : null}
          <Link
            href="/track-order"
            className="inline-flex h-10 items-center justify-center rounded-full border border-[var(--sm-border)] px-5 text-sm font-medium text-foreground transition-colors hover:border-[var(--sm-gold)]"
          >
            Tra cứu đơn hàng
          </Link>
          <Link
            href="/products"
            className="inline-flex h-10 items-center justify-center rounded-full bg-[var(--sm-obsidian)] px-5 text-sm font-medium text-[#faf9f6] dark:bg-[var(--sm-gold)] dark:text-[#0b0d11]"
          >
            Quay về cửa hàng
          </Link>
        </div>
      </div>
    );
  }

  return (
    <div className="mx-auto max-w-lg space-y-5 rounded-3xl border border-[var(--sm-border)] bg-[var(--sm-surface)] p-8 text-center shadow-sm">
      {result.paid ? (
        <CheckCircle2 className="mx-auto size-12 text-emerald-600 dark:text-emerald-400" />
      ) : (
        <XCircle className="mx-auto size-12 text-destructive" />
      )}

      <div className="space-y-2">
        <p className="text-xs font-semibold tracking-[0.2em] text-[var(--sm-gold)] uppercase">
          VNPay Return {result.orderId ? `• Đơn #${result.orderId}` : ""}
        </p>
        <h1 className="font-heading text-2xl font-medium text-foreground">
          {result.paid
            ? "Thanh toán VNPay thành công"
            : "Giao dịch VNPay chưa hoàn tất"}
        </h1>
        <p className="text-sm text-[var(--sm-muted)]">
          {result.message} (Mã phản hồi: {result.rspCode})
        </p>
      </div>

      <div className="flex flex-wrap justify-center gap-3 pt-2">
        {result.orderId ? (
          <Link
            href={`/payment/${result.orderId}`}
            className="inline-flex h-10 items-center justify-center rounded-full bg-[var(--sm-obsidian)] px-5 text-sm font-medium text-[#faf9f6] dark:bg-[var(--sm-gold)] dark:text-[#0b0d11]"
          >
            {result.paid ? "Xem biên lai thanh toán" : "Thử thanh toán lại"}
          </Link>
        ) : null}
        <Link
          href="/products"
          className="inline-flex h-10 items-center justify-center rounded-full border border-[var(--sm-border)] px-5 text-sm font-medium text-foreground transition-colors hover:border-[var(--sm-gold)]"
        >
          Tiếp tục mua sắm
        </Link>
      </div>
    </div>
  );
}
