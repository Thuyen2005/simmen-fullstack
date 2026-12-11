import Link from "next/link";
import type { ReactNode } from "react";

interface ErrorAction {
  label: string;
  href: string;
  variant?: "primary" | "outline";
}

interface ErrorViewProps {
  code: string;
  eyebrow: string;
  title: string;
  description: string;
  digest?: string;
  actions?: ErrorAction[];
  customPrimaryAction?: ReactNode;
}

export function ErrorView({
  code,
  eyebrow,
  title,
  description,
  digest,
  actions = [],
  customPrimaryAction,
}: ErrorViewProps) {
  return (
    <section className="mx-auto flex min-h-[68vh] max-w-3xl flex-col items-center justify-center px-4 py-16 text-center sm:px-6">
      <div className="w-full rounded-3xl border border-[var(--sm-border)] bg-[var(--sm-surface)] px-6 py-12 shadow-sm sm:px-12 sm:py-16">
        <svg
          viewBox="0 0 140 120"
          className="mx-auto mb-6 size-28 text-[var(--sm-gold)]"
          fill="none"
          aria-hidden="true"
        >
          <circle
            cx="70"
            cy="60"
            r="48"
            stroke="currentColor"
            strokeOpacity="0.18"
            strokeWidth="1.25"
            strokeDasharray="4 4"
          />
          <path
            d="M46 42h48l-6 44H52l-6-44Z"
            stroke="currentColor"
            strokeWidth="1.5"
            strokeLinejoin="round"
          />
          <path
            d="M56 42v-6a14 14 0 0 1 28 0v6"
            stroke="currentColor"
            strokeWidth="1.5"
            strokeLinecap="round"
          />
          <text
            x="70"
            y="71"
            textAnchor="middle"
            fill="currentColor"
            fontSize="16"
            fontFamily="Georgia, serif"
            fontWeight="600"
          >
            {code}
          </text>
        </svg>

        <p className="text-xs font-semibold tracking-[0.24em] text-[var(--sm-gold)] uppercase">
          {eyebrow}
        </p>
        <h1 className="font-heading mt-2 text-3xl font-semibold tracking-tight text-foreground sm:text-4xl">
          {title}
        </h1>
        <p className="mx-auto mt-3 max-w-lg text-sm leading-relaxed text-[var(--sm-muted)]">
          {description}
        </p>

        {digest ? (
          <p className="sm-tabular mt-4 inline-flex rounded-full border border-[var(--sm-border)] bg-background px-3 py-1 text-[11px] text-[var(--sm-muted)]">
            Mã tham chiếu: {digest}
          </p>
        ) : null}

        <div className="mt-8 flex flex-wrap items-center justify-center gap-3">
          {customPrimaryAction}
          {actions.map((action) => (
            <Link
              key={action.href}
              href={action.href}
              className={
                action.variant === "outline"
                  ? "inline-flex h-10 items-center justify-center rounded-full border border-[var(--sm-border)] px-6 text-sm font-medium text-foreground transition-colors hover:border-[var(--sm-gold)] hover:text-[var(--sm-gold)]"
                  : "inline-flex h-10 items-center justify-center rounded-full bg-[var(--sm-obsidian)] px-6 text-sm font-medium text-[#faf9f6] transition-opacity hover:opacity-90 dark:bg-[var(--sm-gold)] dark:text-[#0b0d11]"
              }
            >
              {action.label}
            </Link>
          ))}
        </div>
      </div>
    </section>
  );
}
