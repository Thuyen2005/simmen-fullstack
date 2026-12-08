"use client";

import { CheckCircle2, Truck } from "lucide-react";
import { motion, useReducedMotion } from "motion/react";
import { NumberTicker } from "@/components/motion/number-ticker";
import { SM_EASE } from "@/components/motion/motion-config";
import { FREESHIP_THRESHOLD, formatVnd } from "@/lib/format";
import { cn } from "@/lib/utils";

interface FreeshipProgressBarProps {
  totalAmount: number;
  totalItems: number;
  freeshipThreshold?: number;
  remainingForFreeship?: number;
  freeshipPercent?: number;
  className?: string;
}

export function FreeshipProgressBar({
  totalAmount,
  totalItems,
  freeshipThreshold = FREESHIP_THRESHOLD,
  remainingForFreeship,
  freeshipPercent,
  className,
}: FreeshipProgressBarProps) {
  const prefersReduced = useReducedMotion();
  const threshold = freeshipThreshold || FREESHIP_THRESHOLD;
  const remaining =
    remainingForFreeship ?? Math.max(0, threshold - totalAmount);
  const pct =
    freeshipPercent ??
    (threshold > 0
      ? Math.min(100, Math.round((totalAmount / threshold) * 100))
      : 100);
  const unlocked = totalItems > 0 && remaining === 0;

  return (
    <div
      data-testid="freeship-progress"
      className={cn(
        "rounded-2xl border border-[var(--sm-border)] bg-[var(--sm-gold-soft)]/70 p-3.5",
        className
      )}
    >
      <div className="flex items-start gap-2.5 text-xs leading-relaxed">
        {unlocked ? (
          <CheckCircle2 className="mt-0.5 size-4 shrink-0 text-emerald-600 dark:text-emerald-400" />
        ) : (
          <Truck className="mt-0.5 size-4 shrink-0 text-[var(--sm-gold)]" />
        )}
        <p className="text-foreground">
          {totalItems === 0 ? (
            <>
              Miễn phí vận chuyển toàn quốc cho đơn hàng từ{" "}
              <strong className="sm-tabular">{formatVnd(threshold)}</strong>.
            </>
          ) : unlocked ? (
            <span className="font-medium text-emerald-700 dark:text-emerald-300">
              Đơn hàng của bạn đã đủ điều kiện{" "}
              <strong>Miễn phí vận chuyển toàn quốc!</strong>
            </span>
          ) : (
            <>
              Mua thêm{" "}
              <NumberTicker
                value={remaining}
                suffix="₫"
                className="font-bold text-[var(--sm-gold)]"
              />{" "}
              để nhận <strong>Miễn phí vận chuyển</strong>
            </>
          )}
        </p>
      </div>

      <div className="mt-2.5 h-2 w-full overflow-hidden rounded-full bg-background/80">
        <motion.div
          initial={false}
          animate={{ width: `${unlocked ? 100 : pct}%` }}
          transition={
            prefersReduced
              ? { duration: 0 }
              : { duration: 0.45, ease: SM_EASE }
          }
          className={cn(
            "h-full rounded-full",
            unlocked
              ? "bg-emerald-600 dark:bg-emerald-400"
              : "bg-gradient-to-r from-[var(--sm-gold)] to-[var(--sm-gold-light)]"
          )}
        />
      </div>
    </div>
  );
}
