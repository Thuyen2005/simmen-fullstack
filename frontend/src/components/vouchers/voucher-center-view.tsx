"use client";

import { useState } from "react";
import Link from "next/link";
import { ArrowRight, Check, Copy, Sparkles, Tag, Ticket } from "lucide-react";
import { toast } from "sonner";
import { StaggerGrid, StaggerItem } from "@/components/motion/stagger-grid";
import { EmptyState } from "@/components/shared/empty-state";
import { formatVnd } from "@/lib/format";
import type { PublicVoucherDto } from "@/types/api";

interface VoucherCenterViewProps {
  vouchers: PublicVoucherDto[];
  error: string | null;
}

function formatExpiry(raw: string | null): string {
  if (!raw) return "Không giới hạn thời gian";
  try {
    const dt = new Date(raw);
    if (Number.isNaN(dt.getTime())) return "Đang áp dụng";
    return `HSD: ${new Intl.DateTimeFormat("vi-VN", {
      day: "2-digit",
      month: "2-digit",
      year: "numeric",
    }).format(dt)}`;
  } catch {
    return "Đang áp dụng";
  }
}

function formatHeadline(v: PublicVoucherDto): string {
  if (v.discountType === "PERCENT") {
    return `Giảm ${v.discountValue}%`;
  }
  return `Giảm ${formatVnd(v.discountValue)}`;
}

async function copyText(text: string): Promise<boolean> {
  try {
    if (navigator.clipboard && window.isSecureContext) {
      await navigator.clipboard.writeText(text);
      return true;
    }
  } catch {
    // Fallback below
  }
  try {
    const el = document.createElement("textarea");
    el.value = text;
    el.setAttribute("readonly", "true");
    el.style.position = "fixed";
    el.style.left = "-9999px";
    document.body.appendChild(el);
    el.select();
    const ok = document.execCommand("copy");
    document.body.removeChild(el);
    return ok;
  } catch {
    return false;
  }
}

export function VoucherCenterView({ vouchers, error }: VoucherCenterViewProps) {
  const [copiedCode, setCopiedCode] = useState<string | null>(null);

  const handleCopy = async (code: string) => {
    const ok = await copyText(code);
    if (ok) {
      setCopiedCode(code);
      toast.success(`Đã sao chép mã ${code} vào bộ nhớ tạm.`);
      setTimeout(() => {
        setCopiedCode((prev) => (prev === code ? null : prev));
      }, 2500);
    } else {
      toast.info(`Mã ưu đãi của bạn: ${code}`);
    }
  };

  if (error) {
    return (
      <EmptyState
        title="Không thể tải kho ưu đãi"
        description={error}
        actionLabel="Khám phá sản phẩm"
        actionHref="/products"
      />
    );
  }

  if (vouchers.length === 0) {
    return (
      <EmptyState
        title="Hiện chưa có mã ưu đãi công khai mới"
        description="Các chương trình đặc quyền SIMMEN sẽ được cập nhật sớm. Bạn vẫn được miễn phí vận chuyển toàn quốc cho đơn từ 500.000₫."
        actionLabel="Mua sắm ngay"
        actionHref="/products"
      />
    );
  }

  return (
    <StaggerGrid
      immediate
      className="grid gap-5 md:grid-cols-2 lg:grid-cols-3"
    >
      {vouchers.map((voucher) => {
        const isCopied = copiedCode === voucher.code;
        const limit = voucher.usageLimit ?? 0;
        const used = voucher.usedCount ?? 0;
        const remaining = limit > 0 ? Math.max(0, limit - used) : null;
        const usedPct =
          limit > 0 ? Math.min(100, Math.round((used / limit) * 100)) : 0;

        return (
          <StaggerItem key={voucher.voucherId}>
            <article
              data-testid={`voucher-card-${voucher.code}`}
              className="group relative flex h-full flex-col justify-between overflow-hidden rounded-2xl border border-[var(--sm-border)] bg-[var(--sm-surface)] p-6 transition-colors hover:border-[var(--sm-gold)]/70"
            >
              {/* Top ticket accent */}
              <div className="mb-4 flex items-center justify-between gap-2">
                <span className="inline-flex items-center gap-1.5 rounded-full border border-[var(--sm-gold)]/45 bg-[var(--sm-gold-soft)] px-3 py-1 text-[11px] font-semibold tracking-wider text-[var(--sm-gold)] uppercase">
                  <Ticket className="size-3.5" />
                  <span>{voucher.code}</span>
                </span>
                <span className="text-[11px] text-[var(--sm-muted)]">
                  {formatExpiry(voucher.expiresAt)}
                </span>
              </div>

              <div>
                <h2 className="font-heading text-2xl font-semibold text-foreground">
                  {formatHeadline(voucher)}
                </h2>
                <div className="mt-2 space-y-1 text-xs leading-relaxed text-[var(--sm-muted)]">
                  {voucher.discountType === "PERCENT" && voucher.maxDiscount ? (
                    <p>
                      Giảm tối đa{" "}
                      <strong className="sm-tabular text-foreground">
                        {formatVnd(voucher.maxDiscount)}
                      </strong>
                    </p>
                  ) : null}
                  <p>
                    {voucher.minOrderAmount && voucher.minOrderAmount > 0 ? (
                      <>
                        Áp dụng đơn hàng từ{" "}
                        <strong className="sm-tabular text-foreground">
                          {formatVnd(voucher.minOrderAmount)}
                        </strong>
                      </>
                    ) : (
                      "Áp dụng cho mọi giá trị đơn hàng"
                    )}
                  </p>
                </div>

                {remaining !== null ? (
                  <div className="mt-4 space-y-1.5">
                    <div className="flex items-center justify-between text-[11px] text-[var(--sm-muted)]">
                      <span>Lượt sử dụng còn lại</span>
                      <span className="sm-tabular font-medium text-foreground">
                        Còn {remaining} / {limit}
                      </span>
                    </div>
                    <div className="h-1.5 w-full overflow-hidden rounded-full bg-muted">
                      <div
                        className="h-full rounded-full bg-[var(--sm-gold)] transition-all"
                        style={{
                          width:
                            remaining === 0
                              ? "0%"
                              : `${Math.max(8, 100 - usedPct)}%`,
                        }}
                      />
                    </div>
                  </div>
                ) : null}
              </div>

              {/* Ticket divider */}
              <div className="my-5 border-t border-dashed border-[var(--sm-border)]" />

              <div className="flex items-center gap-2.5">
                <button
                  type="button"
                  onClick={() => void handleCopy(voucher.code)}
                  data-testid={`copy-voucher-${voucher.code}`}
                  className="inline-flex h-10 flex-1 items-center justify-center gap-1.5 rounded-full bg-[var(--sm-obsidian)] px-4 text-xs font-medium text-[#faf9f6] transition-colors hover:bg-[#1f2430] dark:bg-[var(--sm-gold)] dark:text-[#0b0d11] dark:hover:bg-[var(--sm-gold-light)]"
                >
                  {isCopied ? (
                    <>
                      <Check className="size-3.5" />
                      <span>Đã sao chép</span>
                    </>
                  ) : (
                    <>
                      <Copy className="size-3.5" />
                      <span>Sao chép mã</span>
                    </>
                  )}
                </button>

                <Link
                  href={`/checkout?voucher=${encodeURIComponent(voucher.code)}`}
                  className="inline-flex h-10 items-center justify-center gap-1 rounded-full border border-[var(--sm-border)] px-4 text-xs font-medium text-foreground transition-colors hover:border-[var(--sm-gold)] hover:text-[var(--sm-gold)]"
                >
                  <span>Dùng ngay</span>
                  <ArrowRight className="size-3.5" />
                </Link>
              </div>
            </article>
          </StaggerItem>
        );
      })}

      {/* Freeship static privilege card */}
      <StaggerItem>
        <article className="flex h-full flex-col justify-between rounded-2xl border border-[var(--sm-gold)]/45 bg-[var(--sm-gold-soft)]/60 p-6">
          <div>
            <span className="inline-flex items-center gap-1.5 rounded-full border border-[var(--sm-gold)]/40 bg-[var(--sm-surface)] px-3 py-1 text-[11px] font-semibold tracking-wider text-[var(--sm-gold)] uppercase">
              <Sparkles className="size-3.5" />
              <span>Tự động áp dụng</span>
            </span>
            <h2 className="font-heading mt-4 text-2xl font-semibold text-foreground">
              Freeship 500.000₫
            </h2>
            <p className="mt-2 text-xs leading-relaxed text-[var(--sm-muted)]">
              Miễn phí vận chuyển toàn quốc trị giá 30.000₫ khi tổng giá trị sản
              phẩm đạt từ 500.000₫ — có thể kết hợp đồng thời cùng mã giảm giá
              Voucher.
            </p>
          </div>

          <div className="mt-6">
            <Link
              href="/products"
              className="inline-flex h-10 w-full items-center justify-center gap-2 rounded-full border border-[var(--sm-gold)] bg-[var(--sm-surface)] px-4 text-xs font-semibold text-foreground transition-colors hover:bg-[var(--sm-gold-soft)]"
            >
              <Tag className="size-3.5 text-[var(--sm-gold)]" />
              <span>Khám phá bộ sưu tập</span>
            </Link>
          </div>
        </article>
      </StaggerItem>
    </StaggerGrid>
  );
}
