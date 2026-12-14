"use client";

import { useEffect, useState } from "react";
import Link from "next/link";
import {
  Award,
  Copy,
  Gift,
  History,
  Loader2,
  Sparkles,
  TicketPercent,
} from "lucide-react";
import { toast } from "sonner";
import { Button } from "@/components/ui/button";
import { EmptyState } from "@/components/shared/empty-state";
import { useStorefront } from "@/components/providers/storefront-provider";
import { ApiClientError, apiFetch } from "@/lib/api-client";
import { copyTextToClipboard } from "@/lib/clipboard";
import { formatVnd } from "@/lib/format";
import { cn } from "@/lib/utils";
import type {
  ApiResponse,
  LoyaltyRedeemResponse,
  LoyaltySummaryDto,
} from "@/types/api";

const TIERS = [
  { name: "Standard", min: 0 },
  { name: "Silver", min: 500 },
  { name: "Gold", min: 2000 },
  { name: "VIP", min: 5000 },
] as const;

function getNextTierInfo(points: number): {
  nextTier: string | null;
  needed: number;
  percent: number;
} {
  for (let i = 0; i < TIERS.length; i++) {
    if (points < TIERS[i].min) {
      const prevMin = i > 0 ? TIERS[i - 1].min : 0;
      const span = TIERS[i].min - prevMin;
      const pct = Math.min(
        100,
        Math.max(0, Math.round(((points - prevMin) / span) * 100))
      );
      return {
        nextTier: TIERS[i].name,
        needed: TIERS[i].min - points,
        percent: pct,
      };
    }
  }
  return { nextTier: null, needed: 0, percent: 100 };
}

function formatTxDate(raw: string): string {
  try {
    return new Intl.DateTimeFormat("vi-VN", {
      dateStyle: "medium",
      timeStyle: "short",
    }).format(new Date(raw));
  } catch {
    return raw;
  }
}

export function LoyaltyView() {
  const { auth, refreshSession } = useStorefront();

  const [data, setData] = useState<LoyaltySummaryDto | null>(null);
  const [loading, setLoading] = useState(true);
  const [loadError, setLoadError] = useState<string | null>(null);
  const [refreshTick, setRefreshTick] = useState(0);
  const [redeeming, setRedeeming] = useState(false);
  const [redeemedResult, setRedeemedResult] =
    useState<LoyaltyRedeemResponse | null>(null);

  useEffect(() => {
    if (!auth?.authenticated) return;
    let active = true;

    async function fetchLoyalty() {
      try {
        const res = await apiFetch<ApiResponse<LoyaltySummaryDto>>(
          "/api/v1/account/loyalty",
          { method: "GET", cache: "no-store" }
        );
        if (!active) return;
        setData(res.data);
        setLoadError(null);
      } catch (err) {
        if (!active) return;
        setLoadError(
          err instanceof ApiClientError
            ? err.message
            : "Không thể tải thông tin SIMMEN Points lúc này."
        );
      } finally {
        if (active) setLoading(false);
      }
    }

    void fetchLoyalty();
    return () => {
      active = false;
    };
  }, [auth?.authenticated, refreshTick]);

  async function handleRedeem() {
    if (!data?.canRedeem || redeeming) return;
    setRedeeming(true);
    try {
      const res = await apiFetch<ApiResponse<LoyaltyRedeemResponse>>(
        "/api/v1/account/loyalty/redeem",
        { method: "POST" }
      );
      setRedeemedResult(res.data);
      toast.success(res.data.message || "Đổi Voucher thành công!");
      await refreshSession();
      setRefreshTick((prev) => prev + 1);
    } catch (err) {
      toast.error(
        err instanceof ApiClientError
          ? err.message
          : "Không thể đổi điểm lúc này."
      );
    } finally {
      setRedeeming(false);
    }
  }

  async function copyCode(code: string) {
    const copied = await copyTextToClipboard(code);
    if (copied) {
      toast.success(`Đã sao chép mã ${code}`);
    } else {
      toast.error("Vui lòng chọn và sao chép mã thủ công.");
    }
  }

  if (loadError && !data) {
    return (
      <EmptyState
        title="Không thể tải điểm thưởng"
        description={loadError}
        actionLabel="Thử lại"
        onRetry={() => {
          setLoadError(null);
          setLoading(true);
          setRefreshTick((n) => n + 1);
        }}
      />
    );
  }

  if (loading || !data) {
    return (
      <div className="space-y-6">
        <div className="h-52 animate-pulse rounded-3xl bg-muted" />
        <div className="h-64 animate-pulse rounded-3xl bg-muted" />
      </div>
    );
  }

  const tierProgress = getNextTierInfo(data.loyaltyPoints);

  return (
    <div className="space-y-6">
      {/* Editorial Loyalty Tier Card */}
      <div className="relative overflow-hidden rounded-3xl border border-[var(--sm-border)] bg-[#14171d] p-6 text-[#f5f3ee] shadow-sm sm:p-8">
        <div className="pointer-events-none absolute -top-20 -right-20 size-60 rounded-full bg-[var(--sm-gold)]/15 blur-3xl" />

        <div className="relative flex flex-wrap items-start justify-between gap-4">
          <div>
            <span className="inline-flex items-center gap-1.5 rounded-full border border-[#d4af68]/40 bg-[#d4af68]/15 px-3 py-1 text-[11px] font-semibold tracking-[0.18em] text-[#d4af68] uppercase">
              <Award className="size-3.5" />
              Hạng {data.loyaltyTier}
            </span>
            <h1 className="mt-3 font-heading text-3xl font-medium text-white sm:text-4xl">
              <span className="sm-tabular">
                {data.loyaltyPoints.toLocaleString("vi-VN")}
              </span>{" "}
              <span className="text-lg font-normal text-[#b9bcc4]">
                SIMMEN Points
              </span>
            </h1>
          </div>

          <Sparkles className="size-8 text-[#d4af68]" strokeWidth={1.5} />
        </div>

        <div className="relative mt-6 space-y-2">
          <div className="flex flex-wrap items-center justify-between gap-2 text-xs text-[#b9bcc4]">
            <span>Tiến trình thăng hạng</span>
            <span className="text-right">
              {tierProgress.nextTier
                ? `Còn ${tierProgress.needed.toLocaleString("vi-VN")} điểm để đạt hạng ${tierProgress.nextTier}`
                : "Bạn đã đạt hạng VIP cao nhất của SIMMEN"}
            </span>
          </div>
          <div className="h-2 overflow-hidden rounded-full bg-white/10">
            <div
              className="h-full rounded-full bg-[#d4af68] transition-all"
              style={{ width: `${tierProgress.percent}%` }}
            />
          </div>
          <div className="flex flex-wrap justify-between gap-x-3 gap-y-1 pt-1 text-[11px] text-[#9ca3af]">
            {TIERS.map((tier) => (
              <span
                key={tier.name}
                className={
                  data.loyaltyTier === tier.name
                    ? "font-semibold text-[#d4af68]"
                    : ""
                }
              >
                {tier.name} ({tier.min})
              </span>
            ))}
          </div>
        </div>
      </div>

      {/* Redeem Card */}
      <div className="rounded-3xl border border-[var(--sm-border)] bg-[var(--sm-surface)] p-6 shadow-sm">
        <div className="flex flex-wrap items-center justify-between gap-4">
          <div className="flex items-start gap-3.5">
            <div className="flex size-11 shrink-0 items-center justify-center rounded-2xl bg-[var(--sm-gold-soft)] text-[var(--sm-gold)]">
              <Gift className="size-6" />
            </div>
            <div>
              <h2 className="font-heading text-xl font-medium text-foreground">
                Đổi điểm lấy Voucher {formatVnd(data.redeemVoucherAmount)}
              </h2>
              <p className="mt-1 text-xs leading-relaxed text-[var(--sm-muted)]">
                Sử dụng{" "}
                <strong className="text-foreground">
                  {data.pointsToRedeemVoucher} điểm
                </strong>{" "}
                để nhận mã giảm trực tiếp {formatVnd(data.redeemVoucherAmount)}{" "}
                cho đơn từ {formatVnd(data.redeemVoucherMinOrder)}.
              </p>
            </div>
          </div>

          <Button
            type="button"
            disabled={!data.canRedeem || redeeming}
            onClick={() => void handleRedeem()}
            data-testid="loyalty-redeem-btn"
            className="h-10 rounded-full bg-[var(--sm-obsidian)] px-6 text-sm font-medium text-[#faf9f6] hover:bg-[var(--sm-obsidian)]/90 disabled:opacity-50 dark:bg-[var(--sm-gold)] dark:text-[#0b0d11]"
          >
            {redeeming ? (
              <>
                <Loader2 className="size-4 animate-spin" />
                Đang đổi mã...
              </>
            ) : data.canRedeem ? (
              `Đổi ngay ${data.pointsToRedeemVoucher} điểm`
            ) : (
              `Cần thêm ${Math.max(0, data.pointsToRedeemVoucher - data.loyaltyPoints)} điểm`
            )}
          </Button>
        </div>

        {redeemedResult ? (
          <div
            data-testid="loyalty-redeemed-banner"
            className="mt-5 flex flex-wrap items-center justify-between gap-3 rounded-2xl border border-emerald-500/35 bg-emerald-500/10 p-4"
          >
            <div className="flex items-center gap-2.5 text-sm text-emerald-700 dark:text-emerald-300">
              <TicketPercent className="size-5 shrink-0" />
              <span>
                Voucher mới của bạn:{" "}
                <strong className="font-mono text-base">
                  {redeemedResult.voucher.code}
                </strong>
              </span>
            </div>
            <div className="flex items-center gap-2">
              <Button
                type="button"
                variant="outline"
                size="sm"
                onClick={() => void copyCode(redeemedResult.voucher.code)}
                className="rounded-full"
              >
                <Copy className="size-3.5" />
                Sao chép mã
              </Button>
              <Link
                href={`/checkout?voucher=${encodeURIComponent(redeemedResult.voucher.code)}`}
                className="inline-flex h-8 items-center justify-center rounded-full bg-[var(--sm-obsidian)] px-4 text-xs font-medium text-[#faf9f6] dark:bg-[var(--sm-gold)] dark:text-[#0b0d11]"
              >
                Dùng ngay
              </Link>
            </div>
          </div>
        ) : null}
      </div>

      {/* Points History */}
      <div className="rounded-3xl border border-[var(--sm-border)] bg-[var(--sm-surface)] p-6 shadow-sm">
        <div className="mb-4 flex items-center gap-2">
          <History className="size-5 text-[var(--sm-gold)]" />
          <h2 className="font-heading text-xl font-medium text-foreground">
            Lịch sử tích & đổi điểm
          </h2>
        </div>

        {data.transactions.length === 0 ? (
          <p className="rounded-2xl border border-dashed border-[var(--sm-border)] p-8 text-center text-sm text-[var(--sm-muted)]">
            Chưa có giao dịch điểm thưởng nào. Hoàn thành đơn hàng đầu tiên để
            nhận điểm SIMMEN Points!
          </p>
        ) : (
          <div className="divide-y divide-[var(--sm-border)] rounded-2xl border border-[var(--sm-border)]">
            {data.transactions.map((tx) => {
              const positive = tx.pointsDelta >= 0;
              return (
                <div
                  key={tx.txId}
                  className="flex flex-wrap items-center justify-between gap-3 p-4 text-sm"
                >
                  <div>
                    <p className="font-medium text-foreground">{tx.reason}</p>
                    <p className="mt-0.5 text-xs text-[var(--sm-muted)]">
                      {formatTxDate(tx.createdAt)}
                      {tx.orderId ? (
                        <>
                          {" • "}
                          <Link
                            href={`/account/orders/${tx.orderId}`}
                            className="text-[var(--sm-gold)] hover:underline"
                          >
                            Xem đơn #{tx.orderId}
                          </Link>
                        </>
                      ) : null}
                    </p>
                  </div>
                  <span
                    className={cn(
                      "sm-tabular font-semibold",
                      positive
                        ? "text-emerald-600 dark:text-emerald-400"
                        : "text-destructive"
                    )}
                  >
                    {positive ? `+${tx.pointsDelta}` : tx.pointsDelta} điểm
                  </span>
                </div>
              );
            })}
          </div>
        )}
      </div>
    </div>
  );
}
