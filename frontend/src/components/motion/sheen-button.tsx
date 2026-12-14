"use client";

import type { ReactNode } from "react";
import Link from "next/link";
import { cn } from "@/lib/utils";

interface SheenBaseProps {
  children: ReactNode;
  className?: string;
  variant?: "obsidian" | "gold" | "outline";
}

const variantStyles: Record<NonNullable<SheenBaseProps["variant"]>, string> = {
  obsidian:
    "bg-[var(--sm-obsidian)] text-[#faf9f6] border border-transparent hover:bg-[#1f2430] dark:bg-[var(--sm-gold)] dark:text-[#0b0d11] dark:hover:bg-[var(--sm-gold-light)]",
  gold: "bg-[var(--sm-gold)] text-[#0b0d11] border border-transparent hover:bg-[var(--sm-gold-light)]",
  outline:
    "bg-transparent text-foreground border border-[var(--sm-border)] hover:border-[var(--sm-gold)] hover:text-[var(--sm-gold)]",
};

const baseStyles =
  "group relative inline-flex items-center justify-center gap-2 overflow-hidden rounded-full px-6 py-2.5 text-sm font-medium tracking-wide transition-all duration-300 focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-[var(--sm-gold)] active:scale-[0.98] disabled:pointer-events-none disabled:opacity-50";

function SheenOverlay() {
  return (
    <span
      aria-hidden="true"
      className="pointer-events-none absolute inset-0 -translate-x-full bg-gradient-to-r from-transparent via-white/20 to-transparent transition-transform duration-700 ease-out group-hover:translate-x-full motion-reduce:hidden"
    />
  );
}

export function SheenLink({
  href,
  children,
  className,
  variant = "obsidian",
}: SheenBaseProps & { href: string }) {
  return (
    <Link
      href={href}
      className={cn(baseStyles, variantStyles[variant], className)}
    >
      <SheenOverlay />
      <span className="relative z-10 inline-flex items-center gap-2">
        {children}
      </span>
    </Link>
  );
}

export function SheenButton({
  children,
  className,
  variant = "obsidian",
  type = "button",
  ...rest
}: SheenBaseProps & React.ButtonHTMLAttributes<HTMLButtonElement>) {
  return (
    <button
      type={type}
      className={cn(baseStyles, variantStyles[variant], className)}
      {...rest}
    >
      <SheenOverlay />
      <span className="relative z-10 inline-flex items-center gap-2">
        {children}
      </span>
    </button>
  );
}
