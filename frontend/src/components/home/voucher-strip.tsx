"use client";

import Link from "next/link";
import { Check, ChevronRight, Copy, Ticket } from "lucide-react";
import { useState } from "react";
import { toast } from "sonner";
import { copyTextToClipboard } from "@/lib/clipboard";
import { formatVnd } from "@/lib/format";
import type { PublicVoucherDto } from "@/types/api";

export function VoucherStrip({ vouchers }: { vouchers: PublicVoucherDto[] }) {
  const [copiedCode, setCopiedCode] = useState<string | null>(null);

  if (vouchers.length === 0) {
    return null;
  }

  const handleCopy = async (code: string) => {
    const ok = await copyTextToClipboard(code);
    if (ok) {
      setCopiedCode(code);
      toast.success(`Đã sao chép mã ${code}. Áp dụng tại trang Thanh toán.`);
      setTimeout(() => {
        setCopiedCode((prev) => (prev === code ? null : prev));
      }, 2200);
    } else {
      toast.info(`Mã ưu đãi của bạn: ${code}`);
    }
  };

  return (
    <section className="border-y border-[var(--sm-border)] bg-[var(--sm-surface)] py-14 lg:py-16">
      <div className="mx-auto max-w-7xl px-4 sm:px-6">
        <div className="mb-8 flex flex-col justify-between gap-4 sm:flex-row sm:items-end">
          <div>
            <span className="text-xs font-semibold tracking-[0.22em] text-[var(--sm-gold)] uppercase">
              Đặc quyền SIMMEN
            </span>
            <h2 className="font-heading mt-2 text-2xl font-semibold tracking-tight text-foreground sm:text-3xl">
              Mã Ưu Đãi Thành Viên
            </h2>
          </div>
          <Link
            href="/vouchers"
            className="group inline-flex items-center gap-1 text-sm font-medium text-foreground underline-offset-4 hover:text-[var(--sm-gold)] hover:underline"
          >
            <span>Xem toàn bộ kho voucher</span>
            <ChevronRight
              className="size-3.5 transition-transform group-hover:translate-x-0.5"
              strokeWidth={1.6}
              aria-hidden="true"
            />
          </Link>
        </div>

        <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-3">
          {vouchers.slice(0, 3).map((v) => {
            const isPercent = v.discountType === "PERCENT";
            const discountText = isPercent
              ? `Giảm ${v.discountValue}%`
              : `Giảm ${formatVnd(v.discountValue)}`;
            const copied = copiedCode === v.code;

            return (
              <div
                key={v.voucherId}
                className="flex items-center justify-between gap-4 rounded-2xl border border-[var(--sm-border)] bg-background p-5 transition-colors hover:border-[var(--sm-gold)]"
              >
                <div className="min-w-0 space-y-1">
                  <div className="inline-flex items-center gap-1.5 text-xs font-semibold tracking-wider text-[var(--sm-gold)] uppercase">
                    <Ticket className="size-3.5" />
                    <span>{v.code}</span>
                  </div>
                  <p className="font-heading text-lg font-semibold text-foreground">
                    {discountText}
                  </p>
                  <p className="text-xs text-[var(--sm-muted)]">
                    {v.minOrderAmount && v.minOrderAmount > 0
                      ? `Đơn tối thiểu ${formatVnd(v.minOrderAmount)}`
                      : "Áp dụng cho mọi đơn hàng"}
                    {isPercent && v.maxDiscount
                      ? ` · Tối đa ${formatVnd(v.maxDiscount)}`
                      : ""}
                  </p>
                </div>

                <button
                  type="button"
                  data-testid={`home-copy-voucher-${v.code}`}
                  onClick={() => void handleCopy(v.code)}
                  className="inline-flex shrink-0 items-center gap-1.5 rounded-full border border-[var(--sm-border)] bg-[var(--sm-surface)] px-3.5 py-2 text-xs font-medium text-foreground transition-colors hover:border-[var(--sm-gold)] hover:text-[var(--sm-gold)]"
                >
                  {copied ? (
                    <>
                      <Check className="size-3.5 text-[var(--sm-gold)]" />
                      <span>Đã chép</span>
                    </>
                  ) : (
                    <>
                      <Copy className="size-3.5" />
                      <span>Sao chép</span>
                    </>
                  )}
                </button>
              </div>
            );
          })}
        </div>
      </div>
    </section>
  );
}
