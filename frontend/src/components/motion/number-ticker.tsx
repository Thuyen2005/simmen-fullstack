"use client";

import { useEffect, useRef, useState } from "react";
import { animate, useReducedMotion } from "motion/react";
import { cn } from "@/lib/utils";

interface NumberTickerProps {
  value: number;
  suffix?: string;
  prefix?: string;
  formatLocale?: boolean;
  className?: string;
}

export function NumberTicker({
  value,
  suffix = "",
  prefix = "",
  formatLocale = true,
  className,
}: NumberTickerProps) {
  const prefersReduced = useReducedMotion();
  const prevValueRef = useRef<number>(value);
  const [display, setDisplay] = useState<number>(value);

  useEffect(() => {
    const startVal = prevValueRef.current;
    prevValueRef.current = value;
    if (prefersReduced || startVal === value) {
      return;
    }
    const controls = animate(startVal, value, {
      duration: 0.55,
      ease: [0.22, 1, 0.36, 1],
      onUpdate: (latest) => setDisplay(Math.round(latest)),
    });
    return () => controls.stop();
  }, [value, prefersReduced]);

  const rendered = prefersReduced ? value : display;
  const formatted = formatLocale
    ? new Intl.NumberFormat("vi-VN").format(rendered)
    : String(rendered);

  return (
    <span className={cn("sm-tabular", className)}>
      {prefix}
      {formatted}
      {suffix}
    </span>
  );
}
